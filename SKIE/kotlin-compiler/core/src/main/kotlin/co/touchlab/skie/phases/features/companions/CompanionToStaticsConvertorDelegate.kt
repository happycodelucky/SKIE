package co.touchlab.skie.phases.features.companions

import co.touchlab.skie.kir.element.KirProperty
import co.touchlab.skie.kir.element.KirSimpleFunction
import co.touchlab.skie.kir.element.forEachAssociatedExportedSirDeclaration
import co.touchlab.skie.phases.features.functions.FileScopeConvertorDelegateScope
import co.touchlab.skie.sir.element.SirExtension
import co.touchlab.skie.sir.element.SirGetter
import co.touchlab.skie.sir.element.SirProperty
import co.touchlab.skie.sir.element.SirScope
import co.touchlab.skie.sir.element.SirSetter
import co.touchlab.skie.sir.element.SirSimpleFunction
import co.touchlab.skie.sir.element.call
import co.touchlab.skie.sir.element.copyValueParametersFrom
import co.touchlab.skie.sir.element.isExported
import co.touchlab.skie.sir.element.shallowCopy
import co.touchlab.skie.util.swift.addFunctionDeclarationBodyWithErrorTypeHandling
import co.touchlab.skie.util.swift.escapeSwiftIdentifier
import io.outfoxx.swiftpoet.CodeBlock
import io.outfoxx.swiftpoet.TypeName

class CompanionToStaticsConvertorDelegate : FileScopeConvertorDelegateScope {

    // region Companion members (declared inside the companion object)

    fun liftCompanionFunction(parent: SirExtension, function: KirSimpleFunction) {
        function.forEachAssociatedExportedSirDeclaration { sirFunction ->
            sirFunction.shallowCopy(parent = parent, scope = SirScope.Static).apply {
                copyValueParametersFrom(sirFunction)

                addCompanionMemberBody(sirFunction)

                configureBridge(function, sirFunction, this)
            }

            sirFunction.isWrappedBySkie = true
        }
    }

    private fun SirSimpleFunction.addCompanionMemberBody(function: SirSimpleFunction) {
        addFunctionDeclarationBodyWithErrorTypeHandling(function) {
            addStatement(
                "return %L%L%T.shared.%L",
                if (function.throws) "try " else "",
                if (function.isAsync) "await " else "",
                // receiverDeclaration is the companion class, so this resolves to the companion Swift type.
                function.kotlinStaticMemberOwnerTypeName,
                function.call(valueParameters),
            )
        }
    }

    fun liftCompanionProperty(parent: SirExtension, property: KirProperty) {
        property.forEachAssociatedExportedSirDeclaration { sirProperty ->
            sirProperty.shallowCopy(parent = parent, scope = SirScope.Static).apply {
                sirProperty.getter?.let {
                    addCompanionMemberGetter(it, sirProperty)
                }

                sirProperty.setter?.let {
                    addCompanionMemberSetter(it, sirProperty)
                }

                property.bridgedSirProperty = this
            }

            sirProperty.isWrappedBySkie = true
        }
    }

    private fun SirProperty.addCompanionMemberGetter(originalGetter: SirGetter, sirProperty: SirProperty) {
        SirGetter(
            attributes = originalGetter.attributes,
        ).apply {
            addFunctionDeclarationBodyWithErrorTypeHandling(sirProperty) {
                addStatement(
                    "return %T.shared.%N",
                    sirProperty.kotlinStaticMemberOwnerTypeName,
                    sirProperty.reference,
                )
            }
        }
    }

    private fun SirProperty.addCompanionMemberSetter(originalSetter: SirSetter, sirProperty: SirProperty) {
        SirSetter(
            attributes = originalSetter.attributes,
            modifiers = originalSetter.modifiers,
        ).apply {
            addFunctionDeclarationBodyWithErrorTypeHandling(sirProperty) {
                addStatement(
                    "%T.shared.%N = %N",
                    sirProperty.kotlinStaticMemberOwnerTypeName,
                    sirProperty.reference,
                    parameterName,
                )
            }
        }
    }

    // endregion

    // region Companion-receiver extensions (top-level `fun <Class>.Companion.foo()`)

    fun liftCompanionExtensionFunction(parent: SirExtension, companionType: TypeName, function: KirSimpleFunction) {
        function.forEachAssociatedExportedSirDeclaration { sirFunction ->
            sirFunction.shallowCopy(parent = parent, scope = SirScope.Static).apply {
                // First value parameter is the Companion receiver; drop it from the static's signature.
                copyValueParametersFrom(sirFunction.valueParameters.drop(1))

                addCompanionExtensionBody(sirFunction, companionType)

                configureBridge(function, sirFunction, this)
            }

            sirFunction.isWrappedBySkie = true
        }
    }

    private fun SirSimpleFunction.addCompanionExtensionBody(function: SirSimpleFunction, companionType: TypeName) {
        addFunctionDeclarationBodyWithErrorTypeHandling(function) {
            // The receiver argument is the companion singleton; remaining arguments are this static's parameters.
            addStatement(
                "return %L%L%T.%L",
                if (function.throws) "try " else "",
                if (function.isAsync) "await " else "",
                // The original extension lives on the file class, so this resolves to the file class type.
                function.kotlinStaticMemberOwnerTypeName,
                function.call(listOf(companionSharedReference(companionType)) + valueParameters.map { it.name.escapeSwiftIdentifier() }),
            )
        }
    }

    fun liftCompanionExtensionProperty(parent: SirExtension, companionType: TypeName, getterFunction: KirSimpleFunction, setterFunction: KirSimpleFunction?) {
        val getter = getterFunction.originalSirFunction.takeIf { it.isExported } ?: return
        val setter = setterFunction?.originalSirFunction?.takeIf { it.isExported }

        SirProperty(
            identifier = getter.identifier,
            parent = parent,
            visibility = getter.visibility,
            type = getter.returnType,
            scope = SirScope.Static,
            deprecationLevel = getter.deprecationLevel,
        ).apply {
            addCompanionExtensionGetter(getter, companionType)

            setter?.let {
                addCompanionExtensionSetter(it, companionType)
            }
        }

        getter.isWrappedBySkie = true
        setter?.isWrappedBySkie = true
    }

    private fun SirProperty.addCompanionExtensionGetter(getter: SirSimpleFunction, companionType: TypeName) {
        SirGetter(
            attributes = getter.attributes,
            throws = getter.throws,
        ).apply {
            addFunctionDeclarationBodyWithErrorTypeHandling(getter) {
                addStatement(
                    "return %T.%L",
                    getter.kotlinStaticMemberOwnerTypeName,
                    getter.call(companionSharedReference(companionType)),
                )
            }
        }
    }

    private fun SirProperty.addCompanionExtensionSetter(setter: SirSimpleFunction, companionType: TypeName) {
        SirSetter(
            attributes = setter.attributes,
            modifiers = setter.modifiers,
            throws = setter.throws,
        ).apply {
            addFunctionDeclarationBodyWithErrorTypeHandling(setter) {
                addStatement(
                    "%T.%L",
                    setter.kotlinStaticMemberOwnerTypeName,
                    setter.call(companionSharedReference(companionType), parameterName.escapeSwiftIdentifier()),
                )
            }
        }
    }

    // endregion

    private fun companionSharedReference(companionType: TypeName): String =
        CodeBlock.toString("%T.shared", companionType)
}
