package dev.athena.study

import jakarta.persistence.AttributeConverter
import jakarta.persistence.Convert
import jakarta.persistence.Converter
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalTime

/** One row of the study_block table. It never leaves the service: the API uses BlockResponse. */
@Entity
@Table(name = "study_block")
class StudyBlock(val userId: Long, details: BlockDetails) {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	var id: Long = 0
		protected set

	@Convert(converter = WeekdayConverter::class)
	var weekday: DayOfWeek = details.weekday
		protected set

	var startTime: LocalTime = details.startTime
		protected set

	var endTime: LocalTime = details.endTime
		protected set

	var activity: String = details.activity
		protected set

	var courseId: Long? = details.courseId
		protected set

	val minutes: Int
		get() = Duration.between(startTime, endTime).toMinutes().toInt()

	/** The only way to change a block, so the rules in BlockDetails always apply. */
	fun change(details: BlockDetails) {
		weekday = details.weekday
		startTime = details.startTime
		endTime = details.endTime
		activity = details.activity
		courseId = details.courseId
	}
}

@Converter
class WeekdayConverter : AttributeConverter<DayOfWeek, Short> {
	override fun convertToDatabaseColumn(weekday: DayOfWeek): Short = weekday.value.toShort()
	override fun convertToEntityAttribute(number: Short): DayOfWeek = DayOfWeek.of(number.toInt())
}
