package co.touchlab.skie.configuration.annotations

/**
 * Configures whether members of the default (unnamed) companion object are exposed in Swift as `static` members
 * on the enclosing type instead of being accessed through the `.companion` accessor.
 *
 * See [co.touchlab.skie.configuration.StaticCompanions.Enabled].
 */
@Target
annotation class StaticCompanions {

    /**
     * Members of the default companion object (and extensions on `<Class>.Companion`) are exposed as `static`
     * members on the enclosing type, e.g. `SharedInstance.shared` instead of `SharedInstance.companion.shared`.
     *
     * When placed on a class or companion object, it applies to all members of the default companion object.
     * When placed on an individual companion member or a `Companion`-receiver extension, it applies only to that declaration.
     */
    @Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY)
    @Retention(AnnotationRetention.BINARY)
    annotation class Enabled

    @Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY)
    @Retention(AnnotationRetention.BINARY)
    annotation class Disabled
}
