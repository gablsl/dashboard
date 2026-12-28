package dev.athena.auth

import org.slf4j.LoggerFactory
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/** Creates the one account of Athena. After that, the sign-up is closed. */
@Service
class SetupService(private val db: JdbcClient, private val passwords: PasswordEncoder) {

	private val log = LoggerFactory.getLogger(javaClass)

	@Transactional(readOnly = true)
	fun isOpen(): Boolean =
		db.sql("select not exists(select 1 from app_user where password_hash <> :none)")
			.param("none", NO_LOGIN).query(Boolean::class.java).single()

	@Transactional
	fun createOwner(account: NewAccount) {
		// One sign-up at a time, until the transaction ends. Without this,
		// two requests at the same moment could both see that there is no account.
		db.sql("select pg_advisory_xact_lock(:key)").param("key", SETUP_LOCK).query { _, _ -> }.list()
		if (!isOpen()) throw SetupClosed()

		// The user from before the login becomes the owner, so the study data stays
		val changed = write("update app_user set email = :email, password_hash = :hash, timezone = :timezone", account)
		if (changed == 0) {
			write("insert into app_user (email, password_hash, timezone) values (:email, :hash, :timezone)", account)
		}
		log.info("The owner account was created")
	}

	private fun write(sql: String, account: NewAccount): Int =
		db.sql(sql)
			.param("email", account.email)
			.param("hash", passwords.encode(account.password))
			.param("timezone", account.timezone.id)
			.update()

	companion object {
		/** Not a valid BCrypt hash, so no password can ever match it. */
		const val NO_LOGIN = "no-login"

		/** Any number, as long as nothing else uses the same one. */
		private const val SETUP_LOCK = 7_301_001L
	}
}
