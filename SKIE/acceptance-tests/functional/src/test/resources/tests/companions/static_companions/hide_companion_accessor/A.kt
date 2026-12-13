package `tests`.`companions`.`static_companions`.`hide_companion_accessor`

import co.touchlab.skie.configuration.annotations.StaticCompanions

@StaticCompanions.Enabled
class A {

    companion object {

        val shared: Int = 42

        fun foo(): Int = 1
    }
}
