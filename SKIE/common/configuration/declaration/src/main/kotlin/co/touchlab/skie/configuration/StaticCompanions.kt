package co.touchlab.skie.configuration

import co.touchlab.skie.configuration.annotations.StaticCompanions

object StaticCompanions {

    /**
     * If true, SKIE exposes members of the default (unnamed) companion object - and extensions on `<Class>.Companion` -
     * as `static` members on the enclosing type. This allows them to be called with conventional Swift syntax,
     * e.g. `SharedInstance.shared` instead of `SharedInstance.companion.shared`.
     *
     * The original companion members remain available through the `.companion` accessor; the generated statics simply
     * forward to the companion singleton.
     *
     * The key is inheritable, so enabling it on a class (or the companion object) applies to all members of the
     * default companion object. The value is resolved with the following precedence:
     * member annotation > companion annotation > class annotation > Gradle group/global > default.
     */
    object Enabled : ConfigurationKey.Boolean, ConfigurationScope.All {

        override val defaultValue: Boolean = false

        override val skieRuntimeValue: Boolean = false

        override val isInheritable: Boolean = true

        override fun findAnnotationValue(configurationTarget: ConfigurationTarget): Boolean? =
            when {
                configurationTarget.hasAnnotation<StaticCompanions.Enabled>() -> true
                configurationTarget.hasAnnotation<StaticCompanions.Disabled>() -> false
                else -> null
            }
    }
}
