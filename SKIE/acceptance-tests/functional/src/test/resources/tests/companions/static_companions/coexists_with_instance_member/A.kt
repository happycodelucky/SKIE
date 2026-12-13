package `tests`.`companions`.`static_companions`.`coexists_with_instance_member`

import co.touchlab.skie.configuration.annotations.StaticCompanions

class A {

    fun foo(): Int = 1

    companion object {

        @StaticCompanions.Enabled
        fun foo(): Int = 2
    }
}
