package `tests`.`companions`.`static_companions`.`companion_extension_function`

import co.touchlab.skie.configuration.annotations.StaticCompanions

class A {

    companion object
}

@StaticCompanions.Enabled
fun A.Companion.bar(i: Int): Int = i + 41
