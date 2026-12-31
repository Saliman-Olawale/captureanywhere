/** Compares the name on a scan with the name of a record: letter case, accents and extra spaces do not count. */
public with sharing class PersonName {
    private static final Map<String, String> ACCENTS = new Map<String, String>{
        'a' => 'àáâãäåāăą',
        'c' => 'çćč',
        'd' => 'ďđ',
        'e' => 'èéêëēėęěẹ',
        'g' => 'ğ',
        'i' => 'ìíîïīįıị',
        'l' => 'ł',
        'n' => 'ñńňǹ',
        'o' => 'òóôõöøōőọ',
        'r' => 'ř',
        's' => 'śşšșṣ',
        't' => 'ťțţ',
        'u' => 'ùúûüūůűụ',
        'y' => 'ýÿ',
        'z' => 'źżž'
    };
    private static final Map<String, String> PLAIN_LETTERS = new Map<String, String>();

    static {
        for (String plainLetter : ACCENTS.keySet()) {
            for (String accented : ACCENTS.get(plainLetter).split('')) {
                PLAIN_LETTERS.put(accented, plainLetter);
            }
        }
    }

    /** When the record has no first name, the last name is enough. */
    public static Boolean isSame(String scanFirst, String scanLast, String recordFirst, String recordLast) {
        return plain(scanLast) == plain(recordLast) &&
            (String.isBlank(recordFirst) || plain(scanFirst) == plain(recordFirst));
    }

    private static String plain(String name) {
        String result = '';
        for (String letter : (name ?? '').normalizeSpace().toLowerCase().split('')) {
            result += PLAIN_LETTERS.get(letter) ?? letter;
        }
        // Some phones write an accent as a character of its own, after the letter.
        return result.replaceAll('\\p{M}', '');
    }
}
