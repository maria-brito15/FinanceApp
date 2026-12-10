package com.financeapp.financeapp.exception;

/** Thrown at login when verification is required and the e-mail is not confirmed yet (HTTP 403). */
public class EmailNotVerifiedException extends RuntimeException {
    public EmailNotVerifiedException() {
        super("Confirme seu e-mail para entrar. Verifique sua caixa de entrada.");
    }
}
