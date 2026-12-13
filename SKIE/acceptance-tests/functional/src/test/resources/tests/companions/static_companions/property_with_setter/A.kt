package `tests`.`companions`.`static_companions`.`property_with_setter`

import co.touchlab.skie.configuration.annotations.StaticCompanions

class A {

    companion object {

        @StaticCompanions.Enabled
        var counter: Int = 0
    }
}
