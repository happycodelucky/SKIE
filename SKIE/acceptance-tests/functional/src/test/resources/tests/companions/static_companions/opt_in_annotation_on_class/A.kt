package `tests`.`companions`.`static_companions`.`opt_in_annotation_on_class`

import co.touchlab.skie.configuration.annotations.StaticCompanions

@StaticCompanions.Enabled
class A {

    companion object {

        val shared: Int = 42

        fun foo(i: Int): Int = i + 1
    }
}
