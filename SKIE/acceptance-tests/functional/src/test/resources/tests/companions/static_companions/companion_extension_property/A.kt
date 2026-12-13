package `tests`.`companions`.`static_companions`.`companion_extension_property`

import co.touchlab.skie.configuration.annotations.StaticCompanions

class A {

    companion object
}

@StaticCompanions.Enabled
val A.Companion.answer: Int
    get() = 42
