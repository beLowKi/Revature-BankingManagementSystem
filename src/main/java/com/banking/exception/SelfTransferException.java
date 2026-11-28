package com.banking.exception;


public class SelfTransferException extends Exception {
	
	public SelfTransferException(String message) {
		super(message);
	}
}
