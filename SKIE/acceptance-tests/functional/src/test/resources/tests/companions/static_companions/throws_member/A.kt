package `tests`.`companions`.`static_companions`.`throws_member`

import co.touchlab.skie.configuration.annotations.StaticCompanions

class A {

    @StaticCompanions.Enabled
    companion object {

        @Throws(Exception::class)
        fun risky(shouldThrow: Boolean): Int {
            if (shouldThrow) {
                throw Exception()
            }

            return 42
        }
    }
}
