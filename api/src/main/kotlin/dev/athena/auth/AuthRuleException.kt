package dev.athena.auth

/** An account rule refused the action. */
sealed class AuthRuleException(message: String) : RuntimeException(message)

class InvalidEmail : AuthRuleException("Enter a valid email address")

class PasswordTooShort(min: Int) : AuthRuleException("The password must have at least $min characters")

class PasswordTooLong : AuthRuleException("The password is too long. Use at most 72 characters, or fewer with accents or emoji")

class UnknownTimezone : AuthRuleException("Unknown time zone")

class WrongEmailOrPassword : AuthRuleException("Wrong email or password")

class SetupClosed : AuthRuleException("Athena already has an account")
