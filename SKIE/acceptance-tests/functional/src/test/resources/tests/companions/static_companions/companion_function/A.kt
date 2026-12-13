package `tests`.`companions`.`static_companions`.`companion_function`

import co.touchlab.skie.configuration.annotations.StaticCompanions

class A {

    companion object {

        @StaticCompanions.Enabled
        fun foo(i: Int, k: Int): Int = i - k
    }
}
