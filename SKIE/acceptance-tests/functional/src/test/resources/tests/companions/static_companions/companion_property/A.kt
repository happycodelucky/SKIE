package `tests`.`companions`.`static_companions`.`companion_property`

import co.touchlab.skie.configuration.annotations.StaticCompanions

class A private constructor(val value: Int) {

    companion object {

        @StaticCompanions.Enabled
        val shared: A = A(42)
    }
}
