package com.billziri.data

import androidx.room.TypeConverter
import java.math.BigDecimal
import java.time.LocalDate

class Converters {
    @TypeConverter fun dateToEpochDay(d: LocalDate?): Long? = d?.toEpochDay()
    @TypeConverter fun epochDayToDate(v: Long?): LocalDate? = v?.let(LocalDate::ofEpochDay)

    // Plain string keeps full precision (quantities like 2.5 or 0.125 kg).
    @TypeConverter fun decimalToString(d: BigDecimal?): String? = d?.toPlainString()
    @TypeConverter fun stringToDecimal(s: String?): BigDecimal? = s?.let(::BigDecimal)
}
