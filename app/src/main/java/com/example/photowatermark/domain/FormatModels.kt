package com.example.photowatermark.domain

enum class WatermarkLineType(val displayName: String) {
    DATE_TIME("Дата и Время"),
    ADDRESS("Адрес"),
    COORDINATES("GPS-координаты"),
    CUSTOM_TEXT("Кастомный текст")
}

enum class DateFormatOption(val displayName: String) {
    NONE("Нет"),
    SHORT_DATE_TIME_SEC("18 дек. 2026 г. 22:49:17"),
    DIGITS_DATE_TIME("18.12.2026 22:49"),
    FULL_DATE_TIME_SEC("пятница, 18 декабря 2026 г. 22:49:17"),
    DIGITS_DATE_TIME_SEC("18.12.2026 22:49:17"),
    SHORT_WITH_MS3("18 дек. 2026 г. 22:49:17.709"),
    SHORT_WITH_MS2("18 дек. 2026 г. 22:49:17.70"),
    SHORT_WITH_MS1("18 дек. 2026 г. 22:49:17.7"),
    FULL_WITH_MS3("пятница, 18 декабря 2026 г. 22:49:17.709"),
    FULL_WITH_MS2("пятница, 18 декабря 2026 г. 22:49:17.70"),
    FULL_WITH_MS1("пятница, 18 декабря 2026 г. 22:49:17.7"),
    DIGITS_WITH_MS3("18.12.2026 22:49:17.709"),
    DIGITS_WITH_MS2("18.12.2026 22:49:17.70"),
    DIGITS_WITH_MS1("18.12.2026 22:49:17.7")
}

enum class AddressFormatOption(val displayName: String) {
    NONE("Нет"),
    COUNTRY_ONLY("Молдова"),
    CITY_ASCII("Chisinau"),
    CITY_LOCALE("Chișinău"),
    STREET_ONLY("Strada Ialoveni"),
    HOUSE_ONLY("102/1"),
    FULL_SINGLE_LINE("102/1, Strada Ialoveni, Chișinău, Молдова"),
    MULTI_LINE_STREET_CITY_COUNTRY("Strada Ialoveni\nChișinău\nМолдова"),
    MULTI_LINE_DUPLICATE_CITY("Strada Ialoveni\nChișinău\nChișinău\nМолдова"),
    MULTI_LINE_HOUSE_CITY("102/1\nChișinău"),
    MULTI_LINE_STREET_CITY_ASCII("Strada Ialoveni\nChișinău\nChisinau")
}

enum class CoordinateFormatOption(val displayName: String) {
    DECIMAL_METERS("47.0029789N 28.7757716E ±100,00m"),
    DMS_EXACT("47°0'10,72404\"N 28°46'32,77776\"E"),
    DMS_EXACT_METERS("47°0'10,72404\"N 28°46'32,77776\"E ±100,00m"),
    DECIMAL_SHORT("47,0030N 28,7758E"),
    DECIMAL_SHORT_METERS("47,0030N 28,7758E ±100,00m"),
    DMS_MEDIUM("47°0'10,724\"N 28°46'32,778\"E"),
    DMS_MEDIUM_METERS("47°0'10,724\"N 28°46'32,778\"E ±100,00m"),
    DMS_SIMPLE("47°0'11\"N 28°46'33\"E"),
    DECIMAL_6DIGITS("47,00298N 28,77577E"),
    DECIMAL_7DIGITS("47,002979N 28,775772E"),
    DECIMAL_7DIGITS_METERS("47,002979N 28,775772E ±100,00m"),
    SIGNED_DECIMAL("+47,0030N +28,7758E"),
    N_E_DECIMAL("N47° 0,179, E28° 46,546"),
    UTM_FORMAT("35T 634995 5207025")
}

enum class ResolutionOption(val displayName: String, val width: Int, val height: Int) {
    RES_3264_2448("3264 x 2448", 3264, 2448),
    RES_3264_1836("3264 x 1836", 3264, 1836),
    RES_2560_1920("2560 x 1920", 2560, 1920),
    RES_2592_1168("2592 x 1168", 2592, 1168),
    RES_1920_1440("1920 x 1440", 1920, 1440),
    RES_2400_1080("2400 x 1080", 2400, 1080),
    RES_1920_1080("1920 x 1080", 1920, 1080),
    RES_1600_1200("1600 x 1200", 1600, 1200),
    RES_1440_1080("1440 x 1080", 1440, 1080),
    RES_1280_960("1280 x 960", 1280, 960),
    RES_1280_720("1280 x 720", 1280, 720),
    RES_800_600("800 x 600", 800, 600),
    RES_864_480("864 x 480", 864, 480)
}

enum class StampPositionOption(val displayName: String) {
    BOTTOM_RIGHT("Внизу справа"),
    BOTTOM_LEFT("Внизу слева"),
    TOP_RIGHT("Вверху справа"),
    TOP_LEFT("Вверху слева")
}

enum class TextSizeOption(val displayName: String, val scaleFactor: Float) {
    SMALL("Мелкий", 0.018f),
    MEDIUM("Средний", 0.025f),
    LARGE("Крупный", 0.035f)
}

enum class TextColorOption(val displayName: String, val argb: Int) {
    WHITE("Белый", 0xFFFFFFFF.toInt()),
    BLACK("Черный", 0xFF000000.toInt()),
    YELLOW("Желтый", 0xFFFFD700.toInt()),
    BLUE("Голубой", 0xFF00A8E8.toInt())
}

enum class TextStyleOption(val displayName: String) {
    DEFAULT("Шрифт по умолчанию"),
    BOLD("Жирный"),
    ITALIC("Курсив"),
    BOLD_ITALIC("Жирный Курсив")
}
