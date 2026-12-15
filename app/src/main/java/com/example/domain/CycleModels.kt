package com.example.domain

enum class FlowLevel(val label: String) {
  NONE("None"),
  SPOTTING("Spotting"),
  LIGHT("Light"),
  MEDIUM("Medium"),
  HEAVY("Heavy");

  val isMenstrualFlow: Boolean
    get() = this == LIGHT || this == MEDIUM || this == HEAVY
}

enum class MoodType(val label: String) {
  CALM("Calm"),
  HAPPY("Happy"),
  ENERGETIC("Energetic"),
  TIRED("Tired"),
  SENSITIVE("Sensitive"),
  ANXIOUS("Anxious"),
}

enum class SymptomType(val label: String) {
  CRAMPS("Cramps"),
  BLOATING("Bloating"),
  HEADACHE("Headache"),
  FATIGUE("Fatigue"),
  BACKACHE("Backache"),
  TENDER_BREASTS("Tender breasts"),
  ACNE("Acne"),
  CRAVINGS("Cravings"),
}

enum class CervicalMucusType(val label: String) {
  NONE("Not logged"),
  DRY("Dry"),
  STICKY("Sticky"),
  CREAMY("Creamy"),
  WATERY("Watery"),
  EGG_WHITE("Egg white");

  val isFertileSign: Boolean
    get() = this == WATERY || this == EGG_WHITE
}

enum class CyclePhase(val label: String, val subtitle: String) {
  MENSTRUAL("Menstrual Phase", "Rest & gentle care"),
  FOLLICULAR("Follicular Phase", "Energy begins to rise"),
  FERTILE("Fertile Window", "Notice your body's cues"),
  OVULATION("Ovulation Day", "Peak fertility window"),
  LUTEAL("Luteal Phase", "Winding down gently"),
  PREDICTED_PERIOD("Expected Period", "Cycle start approaching"),
}

enum class ThemeMode(val label: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark"),
}

enum class TrackingGoal(val label: String, val description: String) {
  TRACK_CYCLE("Track my cycle", "Predict upcoming periods and cycle patterns"),
  FERTILITY_AWARENESS("Fertility & ovulation", "Estimate fertile windows, BBT, and mucus cues"),
  SYMPTOM_WELLNESS("Understand symptoms", "Discover personal links between mood, sleep, and phases"),
}
