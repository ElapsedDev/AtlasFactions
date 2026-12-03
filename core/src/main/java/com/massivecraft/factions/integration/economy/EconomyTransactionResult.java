package com.massivecraft.factions.integration.economy;


public final class EconomyTransactionResult {

    private final boolean successful;
    private final double amount;
    private final double balance;
    private final String error;

    private EconomyTransactionResult(boolean successful, double amount, double balance, String error) {
        this.successful = successful;
        this.amount = amount;
        this.balance = balance;
        this.error = error == null ? "" : error;
    }

    public static EconomyTransactionResult success(double amount, double balance) {
        return new EconomyTransactionResult(true, amount, balance, "");
    }

    public static EconomyTransactionResult failure(double amount, double balance, String error) {
        return new EconomyTransactionResult(false, amount, balance, error);
    }

    public boolean isSuccessful() {
        return successful;
    }

    public double getAmount() {
        return amount;
    }

    public double getBalance() {
        return balance;
    }

    public String getError() {
        return error;
    }
}
