package com.majek.hazmny.data.database

/**
 * The schema version this build writes. Tests compare against it instead of a literal.
 *
 * في ملف لوحده بقصد: kapt بيسيب قيمة الـannotation فاضية (null) لو الثابت مش موجود،
 * والبناء بيفشل من غير رسالة واضحة.
 */
const val HAZMNY_SCHEMA_VERSION = 17
