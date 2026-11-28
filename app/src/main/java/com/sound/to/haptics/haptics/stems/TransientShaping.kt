package com.sound.to.haptics.haptics.stems

enum class TransientShaping(val tag: String, val label: String) {
    PUNCH("punch3", "Punch"),
    CONTINUOUS("cont1", "Continuous chain"),
    ;

    companion object {
        fun current(): TransientShaping =
            entries.getOrElse(com.sound.to.haptics.settings.AppSettings.state.value.transientShaping) { PUNCH }
    }
}
