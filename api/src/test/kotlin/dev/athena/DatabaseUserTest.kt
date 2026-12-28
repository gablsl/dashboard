package dev.athena

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest
import org.springframework.context.annotation.Import
import org.springframework.dao.DataAccessException
import org.springframework.jdbc.core.simple.JdbcClient
import java.sql.SQLException
import kotlin.test.assertEquals

/** If someone finds a hole in the API, these limits reduce the damage. */
@JdbcTest
@Import(TestcontainersConfiguration::class)
class DatabaseUserTest(@Autowired private val db: JdbcClient) {

	@Test
	fun `the API user is not an administrator`() {
		val powers = db.sql(
			"""
			select current_user || ' ' || (rolsuper or rolcreatedb or rolcreaterole or rolreplication or rolbypassrls)
			from pg_roles where rolname = current_user
			""",
		).query(String::class.java).single()

		assertEquals("athena_api false", powers)
	}

	@ParameterizedTest
	@ValueSource(
		strings = [
			"create table hacked (id int)",
			"drop table study_session",
			"alter table app_user add column hacked int",
			"truncate study_session",
			"create role hacked",
			"select * from flyway_schema_history",
			"copy app_user to program 'cat'",
		],
	)
	fun `the API user cannot change tables or control the server`(sql: String) {
		val error = assertThrows<DataAccessException> { db.sql(sql).update() }

		assertEquals("42501", (error.rootCause as SQLException).sqlState) // PostgreSQL code for "not allowed"
	}
}
