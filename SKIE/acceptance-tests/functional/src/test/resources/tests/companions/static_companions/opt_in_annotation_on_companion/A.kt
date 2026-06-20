package `tests`.`companions`.`static_companions`.`opt_in_annotation_on_companion`

import co.touchlab.skie.configuration.annotations.StaticCompanions

class A {

    @StaticCompanions.Enabled
    companion object {

        val shared: Int = 42

        fun foo(i: Int): Int = i + 1
    }
}
