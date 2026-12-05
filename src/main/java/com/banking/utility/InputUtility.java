package com.banking.utility;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Scanner;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Class containing utility methods for gathering user input.
 */
public final class InputUtility {

	// src https://stackoverflow.com/questions/5762491/how-to-print-color-in-console-using-system-out-println
	// ANSI Escape sequence to reset text color
	public static final String ANSI_RESET = "\u001B[0m";

	// ANSI Escape sequences for various colors
	public static final String ANSI_GREEN = "\u001B[32m";
	public static final String ANSI_RED = "\u001B[31m";
	public static final String ANSI_YELLOW = "\u001B[33m";


	// "Clears" console output
	public static void clearScreen() {

		// This kind of ANSI escape doesn't work
		// with Eclipse's console :(
		// so I do both this and printing a ton of blank lines to simulate a screen clear
		System.out.print("\033[H\033[2J");
		System.out.flush();

		for ( int i = 0; i < 50; i++ ) {

			System.out.println();

		}

	}


	/**
	 * Loops until the user gives input which satisfies the given {@link Predicate}.
	 * 
	 * @param  sc                       Scanner to be used
	 * @param  pred                     Predicate that input must fulfill
	 * @param  newLine                  If true, a newline is output before
	 * @return                          Input that satisfies the predicate
	 * @throws IllegalArgumentException
	 */
	@SuppressWarnings( "unchecked" )
	public static <T> T getConditionalInput(
		final Scanner sc, 
		final Predicate<T> pred,
		final Class<T> clazz,
		boolean newLine,
		final String errMessage 
	) throws IllegalArgumentException {

		T input = null;

		while ( !pred.test( input ) ) {

			final String line = sc.nextLine();

			try {
				if ( clazz == String.class ) {
					input = (T) line;

				} else if ( clazz == Integer.class ) {
					input = (T) Integer.valueOf( line );

				} else if ( clazz == Long.class ) {
					input = (T) Long.valueOf(line);
					
				} else if ( clazz == Double.class ) {
					input = (T) Double.valueOf( line );

				} else {
					throw new IllegalArgumentException( "Unsupported conditional input type" );
				}

			} catch ( Exception e ) {
				System.out.println( ANSI_RED + errMessage + ANSI_RESET );
				continue;
			}

			if ( !pred.test( input ) ) {
				if ( newLine ) {
					System.out.print( '\n' );
				}
				System.out.println( ANSI_RED + errMessage + ANSI_RESET );
			}
		}

		return input;

	}


	/**
	 * Alias for
	 * {@link #getConditionalInput(Scanner, Predicate, Class, boolean, String)}
	 * to get a non-empty String from the user.
	 */
	public static String getNonEmptyString( final Scanner sc, boolean newLine ) {
		return getConditionalInput(
			sc, 
			s -> ( s != null && s.length() > 0 ), 
			String.class, 
			newLine, 
			"Invalid String; cannot be empty"
		);
	}


	/**
	 * Alias for {@link #getConditionalInput(Scanner, Predicate, Class, boolean, String)}
	 * to get an integer greater than 0 from user.
	 */
	public static Integer getNonNegativeInt(final Scanner sc, boolean newLine) {
		return getConditionalInput(
			sc, 
			x -> (x != null && x > 0),
			Integer.class, 
			newLine,
			"Invalid integer; must be greater than 0" 
		);
	}

	
	/**
	 * Alias for {@link #getConditionalInput(Scanner, Predicate, Class, boolean, String)}
	 * to get a long greater than 0 from user.
	 */
	public static Long getNonNegativeLong(final Scanner sc, boolean newLine) {
		return getConditionalInput(
			sc, 
			x -> (x != null && x > 0L),
			Long.class, 
			newLine,
			"Invalid long; must be greater than 0" 
		);
	}
	
	
	/**
	 * Dialogue to select an item from a list. Prints input as a numbered list,
	 * selecting based on user input.
	 * 
	 * @param  lst List to select from
	 * @return     User-selected item
	 */
	public static <T> T selectFromList( final Scanner sc, final List<? extends T> lst ) {
		return selectFromList( sc, lst, T::toString );
	}


	/**
	 * Dialogue to select an item from a list. Prints input as a numbered list,
	 * selecting based on user input.
	 * 
	 * @param  sc                   Scanner to use
	 * @param  lst                  List of items to select from
	 * @param  mapper               Maps List items to a display string
	 * @return                      Selected item
	 * @throws NullPointerException If any argument is null
	 */
	public static <T> T selectFromList(
		final Scanner sc,
		final List<? extends T> lst,
		Function<T, String> mapper
	) throws NullPointerException {

		// Null Scanner is checked here, unlike other arguments
		// because it isn't used until after the main loop through the collection.
		// It would be inefficient to wait until after a potentially large collection is iterated
		// through to validate.
		if ( sc == null ) {
			throw new NullPointerException( "Invalid Scanner; must not be null" );
		}

		// Catching empty list
		if ( lst.isEmpty() ) {
			return null;
		}

		final Integer choice = selectMenuOption(sc, lst.stream().map(mapper).toList());
		if (choice == null) {
			return null;
		}
		
		return lst.get(choice - 1);

	}


	/**
	 * Prints an enumerated display of the given option strings and prompts the user
	 * to make a selection. Returns the number selected, not the index.
	 * 
	 * @param sc 		Scanner object to get user selection
	 * @param options 	List of options to print
	 */
	public static Integer selectMenuOption( final Scanner sc, final List<String> options ) {

		// Null Scanner is checked here, unlike other arguments
		// because it isn't used until after the main loop through the collection.
		// It would be inefficient to wait until after a potentially large collection is iterated
		// through to validate.
		if ( sc == null ) {
			throw new NullPointerException( "Invalid Scanner; must not be null" );
		}

		// Catching empty list
		if ( options.isEmpty() ) {
			return null;
		}

		// Displaying options
		printEnumeratedList(options);
		
		// Getting user selection
		final int numChoices = options.size();
		System.out.print( "\nEnter selection [1-" + numChoices + "]: " );

		return getConditionalInput(
			sc,
			x -> ( x != null && x >= 1 && x <= numChoices ),
			Integer.class,
			false,
			"Invalid choice"
		);
		
	}
	
	
	/**
	 * Prints a list of rows as a table. "headers" will be before any data.
	 * 
	 * @param headers 	List of column headers
	 * @param rows		List of cell contents
	 * @param colWidth	Width of every column
	 */
	public static void printTable(
		final List<String> headers,
		final List<List<Object>> rows,
		int colWidth
	) {

		List<Integer> colWidths = Arrays.asList(new Integer[headers.size()]);
		Collections.fill(colWidths, colWidth);
		printTable(headers, rows, colWidths);
		
	}


	/**
	 * Prints a list of rows as a table. "headers" will be before any data.
	 * 
	 * @param headers 	List of column headers
	 * @param rows		List of cell contents
	 * @param colWidths	Per-column width
	 */
	public static void printTable(
		final List<String> headers,
		final List<List<Object>> rows,
		List<Integer> colWidths
	) {
		
		final int numColumns = headers.size();
		
		// Catching invalid arguments
		if ( numColumns <= 0 ) {
			throw new IllegalArgumentException(
				"Invalid column config; values must be greater than 0"
			);
		}
		if ( colWidths.size() != numColumns ) {
			throw new IllegalArgumentException(
				"Mismatch # of column(s); " + numColumns + " headers but " + colWidths.size() + " column sizes"
			);
		}

		// Formattable strings
		final String header = formatRow(headers, colWidths, " ");
		
		// This is just a rowString filled with '-' and enclosed with '+'
		List<String> spaces = Arrays.asList(new String[numColumns]);
		Collections.fill(spaces, " ");
		final String div = formatRow(spaces, colWidths, "+").replaceAll(" ", "-");
		
		// Printing header
		System.out.println( ANSI_YELLOW + header.formatted( headers.toArray() ) + ANSI_RESET );
		System.out.println(div);

		// Printing rows
		for ( final List<?> row : rows ) {
			if ( row.size() != numColumns ) {
				throw new IllegalArgumentException(
					"Column mismatch: Expected " + numColumns +
						" but received row of size " + row.size()
				);
			}
			
			System.out.println(formatRow(row, colWidths, "|"));
		}
		
		// Bottom
		System.out.println(div);
		
	}


	/**
	 * Displays a list of objects with added numbers, starting at 1.
	 * 
	 * @param lst 		List of objects
	 * @param mapper	Function to map list items to a string 
	 */
	public static <T> void printEnumeratedList(
		final List<? extends T> lst,
		Function<T, String> mapper
	) {

		// Displaying collection items
		int count = 0;

		for ( final T item : lst ) {
			count++;
			System.out.printf( "\t%-6s%3.50s\n", ( count + ")" ), mapper.apply( item ) );
		}

	}


	/**
	 * Displays a list of objects with added numbers, starting at 1.
	 * 
	 * @param lst 		List of objects
	 */
	public static void printEnumeratedList(final List<String> lst) {
		printEnumeratedList(lst, i -> i);
	}
	

	/**
	 * Used to format rows of 'printTable'	
	 */
	private static String formatRow( 
		final List<?> row, 
		final List<Integer> colWidths, 
		final String div 
	) {

		// Catching illegal arguments
		if ( row.size() != colWidths.size() ) {
			throw new IllegalArgumentException(
				"Mismatch column #; row=" + row.size() + " colWidths=" + colWidths.size()
			);
		}
		
		StringBuilder sb = new StringBuilder();
		
		// Adding one cell at a time
		for ( int i = 0; i < row.size(); i++ ) {
			
			final String col = (row.get(i) == null) 
				? "NULL"
				: row.get(i).toString();
			
			int width = colWidths.get(i);

			// Adding divider
			sb.append(div);
			
			sb.append(String.format("%" + width + "." + width + "s", col));
			
			// Final right divider
			if (i == row.size() - 1) {
				sb.append(div);
			}
		}
		
		return sb.toString();
		
	}
	
	
}
