package co.touchlab.skie.phases.features.companions

import co.touchlab.skie.configuration.StaticCompanions
import co.touchlab.skie.kir.element.KirCallableDeclaration
import co.touchlab.skie.kir.element.KirClass
import co.touchlab.skie.kir.element.KirConstructor
import co.touchlab.skie.kir.element.KirProperty
import co.touchlab.skie.kir.element.KirSimpleFunction
import co.touchlab.skie.kir.element.associatedExportedSirDeclarations
import co.touchlab.skie.oir.element.kirClassOrNull
import co.touchlab.skie.phases.SirPhase
import co.touchlab.skie.sir.element.SirClass
import co.touchlab.skie.sir.element.SirExtension
import co.touchlab.skie.sir.element.SirProperty
import co.touchlab.skie.sir.element.SirScope
import co.touchlab.skie.sir.element.isExported
import co.touchlab.skie.sir.element.resolveAsKirClass
import co.touchlab.skie.sir.type.NullableSirType
import co.touchlab.skie.sir.type.OirDeclaredSirType
import co.touchlab.skie.sir.type.SirDeclaredSirType
import co.touchlab.skie.sir.type.SirType
import io.outfoxx.swiftpoet.TypeName

class CompanionToStaticsPhase(
    context: SirPhase.Context,
) : SirPhase {

    private val delegate = CompanionToStaticsConvertorDelegate()

    context(SirPhase.Context)
    override suspend fun execute() {
        liftCompanionMembers()
        liftCompanionExtensions()
    }

    // region Companion members

    context(SirPhase.Context)
    private fun liftCompanionMembers() {
        kirProvider.kotlinClasses
            .filter { it.kind != KirClass.Kind.CompanionObject }
            .mapNotNull { enclosing -> enclosing.defaultCompanion?.let { enclosing to it } }
            .forEach { (enclosing, companion) ->
                val liftableMembers = companion.callableDeclarations.filter { it.isLiftable }
                if (liftableMembers.isEmpty()) return@forEach

                val parent = enclosing.staticsExtension

                liftableMembers.forEach { liftCompanionMember(parent, it) }

                hideCompanionAccessorIfFullyLifted(enclosing, companion)
            }
    }

    /**
     * Best-effort cosmetic hiding: if every exported companion member was lifted to a static, the `.companion`
     * accessor on the enclosing class is no longer needed publicly, so mark it `swift-private`.
     * The accessor (and companion class) remain reachable so the generated statics can still forward through `.shared`.
     */
    private fun hideCompanionAccessorIfFullyLifted(enclosing: KirClass, companion: KirClass) {
        val allLiftableMembersLifted = companion.callableDeclarations
            .filter { it.isLiftable }
            .all { member -> member.associatedExportedSirDeclarations.all { it.isWrappedBySkie } }

        if (!allLiftableMembersLifted) return

        enclosing.originalSirClass.companionAccessorProperty?.let {
            it.isHidden = true
        }
    }

    private val SirClass.companionAccessorProperty: SirProperty?
        get() = declarations
            .filterIsInstance<SirProperty>()
            .firstOrNull { it.identifier == COMPANION_ACCESSOR_IDENTIFIER && it.scope == SirScope.Static && it.isExported }

    private fun liftCompanionMember(parent: SirExtension, member: KirCallableDeclaration<*>) {
        when (member) {
            is KirConstructor -> Unit // Companion constructors are not exposed and have nothing to lift.
            is KirProperty -> delegate.liftCompanionProperty(parent, member)
            is KirSimpleFunction -> when (member.kind) {
                KirSimpleFunction.Kind.Function -> delegate.liftCompanionFunction(parent, member)
                // Property accessors are handled via their KirProperty above.
                is KirSimpleFunction.Kind.PropertyGetter, is KirSimpleFunction.Kind.PropertySetter -> Unit
            }
        }
    }

    // endregion

    // region Companion-receiver extensions (top-level `fun <Class>.Companion.foo()`)

    context(SirPhase.Context)
    private fun liftCompanionExtensions() {
        kirProvider.kotlinClasses
            .filter { it.kind == KirClass.Kind.File }
            .flatMap { it.callableDeclarations }
            .filterIsInstance<KirSimpleFunction>()
            .filter { it.origin == KirCallableDeclaration.Origin.Extension }
            .filter { it.isStaticCompanionEnabled }
            .forEach { liftCompanionExtension(it) }
    }

    context(SirPhase.Context)
    private fun liftCompanionExtension(function: KirSimpleFunction) {
        val sirFunction = function.originalSirFunction
        val receiverType = sirFunction.valueParameters.firstOrNull()?.type ?: return
        val receiverKirClass = receiverType.resolveToKirClass() ?: return

        if (receiverKirClass.kind != KirClass.Kind.CompanionObject) return
        if (!receiverKirClass.isDefaultCompanion) return

        val enclosing = receiverKirClass.parent as? KirClass ?: return
        val companionType = receiverKirClass.companionSwiftTypeName
        val parent = enclosing.staticsExtension

        when (val kind = function.kind) {
            KirSimpleFunction.Kind.Function -> delegate.liftCompanionExtensionFunction(parent, companionType, function)
            is KirSimpleFunction.Kind.PropertyGetter ->
                delegate.liftCompanionExtensionProperty(parent, companionType, function, kind.associatedSetter)
            is KirSimpleFunction.Kind.PropertySetter -> {
                // Property wrapper must be generated only once - from the getter, unless the property is set-only.
                if (kind.associatedGetter == null) {
                    delegate.liftCompanionExtensionProperty(parent, companionType, function, null)
                }
            }
        }
    }

    // endregion

    private val KirCallableDeclaration<*>.isStaticCompanionEnabled: Boolean
        get() = this.configuration[StaticCompanions.Enabled]

    /**
     * A companion member is liftable if the feature is enabled for it and it is a "real" declaration.
     * Fake overrides (e.g. `isEqual`/`hash`/`description` inherited from `Any`/`NSObject`) and constructors are skipped:
     * they already exist as statics on the enclosing type or are not meaningful to forward.
     */
    private val KirCallableDeclaration<*>.isLiftable: Boolean
        get() {
            val isReal = when (this) {
                is KirSimpleFunction -> !isFakeOverride
                is KirProperty -> !isFakeOverride
                is KirConstructor -> false
            }

            return isReal && isStaticCompanionEnabled
        }

    context(SirPhase.Context)
    private val KirClass.staticsExtension: SirExtension
        get() = sirProvider.getExtension(
            classDeclaration = originalSirClass,
            parent = namespaceProvider.getNamespaceFile(this),
        )

    private val KirClass.defaultCompanion: KirClass?
        get() = companionObject?.takeIf { it.isDefaultCompanion }

    private val KirClass.isDefaultCompanion: Boolean
        get() = kind == KirClass.Kind.CompanionObject && kotlinIdentifier == DEFAULT_COMPANION_IDENTIFIER

    private val KirClass.companionSwiftTypeName: TypeName
        get() = originalSirClass.defaultType.evaluate().swiftPoetTypeName

    private fun SirType.resolveToKirClass(): KirClass? =
        when (this) {
            is SirDeclaredSirType -> declaration.resolveAsKirClass()
            is OirDeclaredSirType -> declaration.kirClassOrNull
            is NullableSirType -> type.resolveToKirClass()
            else -> null
        }

    companion object {

        // Kotlin's default name for an unnamed companion object.
        private const val DEFAULT_COMPANION_IDENTIFIER = "Companion"

        // The Swift name of the accessor that Kotlin/Native generates for the companion object.
        private const val COMPANION_ACCESSOR_IDENTIFIER = "companion"
    }
}
