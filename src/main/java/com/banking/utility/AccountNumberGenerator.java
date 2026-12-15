package com.banking.utility;

import java.time.Instant;
import java.util.Random;

public class AccountNumberGenerator {
    
    // The number of digits that generated numbers will have.
    public static final int NUM_DIGITS = 10;
    
    // Lowest number returned by generator
    public static final long LOWER_BOUND = (long)Math.pow(10, NUM_DIGITS - 1);

    // Highest number returned by generator
    public static final long UPPER_BOUND = ( LOWER_BOUND * 10 ) - 1;
    
    // Random number generator seeded to machine time
    private static final Random rng = new Random(Instant.now().getEpochSecond());
    

    private AccountNumberGenerator() {}
    
    
    // Returns the next randomly-generated Account number.
    // This does not check for clashes in the database.
    public static long next() {
        return rng.nextLong(LOWER_BOUND, UPPER_BOUND);
    }
    // 2931457988 3440082893
}
