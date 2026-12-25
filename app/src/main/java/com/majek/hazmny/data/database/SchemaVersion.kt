package com.majek.hazmny.data.database

/**
 * The schema version this build writes. Tests compare against it instead of a literal.
 *
 * في ملف لوحده بقصد: kapt بيسيب قيمة الـannotation فاضية (null) لما الثابت يكون في نفس
 * ملف الـ@Database، والبناء بيفشل عند أول بناء من غير كاش.
 */
const val HAZMNY_SCHEMA_VERSION = 17
