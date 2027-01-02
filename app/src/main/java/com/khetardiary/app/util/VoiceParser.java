package com.khetardiary.app.util;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts an amount and an expense category from a spoken sentence in English or Gujarati.
 * Examples: "seeds five hundred" -> 500, seeds; "ખાતર પાંચસો રૂપિયા" -> 500, fertilizer.
 */
public final class VoiceParser {

    public static class Result {
        /** Parsed amount, or 0 when nothing could be understood. */
        public double amount;
        /** Expense type key (seeds, fertilizer, medicine, equipment ...), or null when no category word was found. */
        public String type;
    }

    private static final Pattern NUMBER = Pattern.compile("\\d+(?:\\.\\d+)?");
    private static final char[] GU_DIGITS = {'૦', '૧', '૨', '૩', '૪', '૫', '૬', '૭', '૮', '૯'};
    private static final char[] HI_DIGITS = {'०', '१', '२', '३', '४', '५', '६', '७', '८', '९'};

    /** Type key followed by keywords. First matching group wins, so order matters. */
    private static final String[][] KEYWORDS = {
            {"seeds", "seed", "seeds", "બિયારણ", "બીજ", "બિયા", "બિયાણ", "बीज", "बियारण"},
            {"fertilizer", "fertilizer", "fertiliser", "urea", "dap", "ખાતર", "યુરિયા", "ડીએપી", "खाद", "उर्वरक", "यूरिया"},
            {"medicine", "medicine", "pesticide", "spray", "દવા", "જંતુનાશક", "છંટકાવ", "ઝેર", "दवा", "दवाई", "कीटनाशक", "छिड़काव"},
            {"labour", "labour", "labor", "wages", "મજૂરી", "મજુરી", "મજૂર", "પગાર", "રોજી", "मजदूरी", "मज़दूरी", "मजदूर", "मज़दूर"},
            {"irrigation", "irrigation", "water", "pump", "પિયત", "સિંચાઈ", "પાણી", "પંપ", "सिंचाई", "पानी", "पंप"},
            {"equipment", "tractor", "machine", "machinery", "equipment", "harvester", "ટ્રેક્ટર", "મશીન", "ઓજાર", "સાધન", "ખેડ", "વાવ", "ट्रैक्टर", "मशीन", "औजार", "हल"},
            {"transport", "transport", "diesel", "petrol", "ટ્રાન્સપોર્ટ", "ટ્રાન્સફર", "ભાડું", "ભાડુ", "વાહન", "ડીઝલ", "પેટ્રોલ", "ટેમ્પો", "ट्रांसपोर्ट", "डीजल", "पेट्रोल", "टेंपो"},
            {"land", "rent", "land", "જમીન", "ભાડું", "ભાડુ", "રેન્ટ", "जमीन", "किराया", "भाड़ा"}
    };

    private VoiceParser() {
    }

    private static Map<String, Integer> words;

    private static void put(Map<String, Integer> m, int value, String... keys) {
        for (String k : keys) m.put(k, value);
    }

    private static Map<String, Integer> words() {
        if (words != null) return words;
        Map<String, Integer> m = new HashMap<>();
        // English
        put(m, 1, "one");
        put(m, 2, "two");
        put(m, 3, "three");
        put(m, 4, "four");
        put(m, 5, "five");
        put(m, 6, "six");
        put(m, 7, "seven");
        put(m, 8, "eight");
        put(m, 9, "nine");
        put(m, 10, "ten");
        put(m, 11, "eleven");
        put(m, 12, "twelve");
        put(m, 13, "thirteen");
        put(m, 14, "fourteen");
        put(m, 15, "fifteen");
        put(m, 16, "sixteen");
        put(m, 17, "seventeen");
        put(m, 18, "eighteen");
        put(m, 19, "nineteen");
        put(m, 20, "twenty");
        put(m, 30, "thirty");
        put(m, 40, "forty");
        put(m, 50, "fifty");
        put(m, 60, "sixty");
        put(m, 70, "seventy");
        put(m, 80, "eighty");
        put(m, 90, "ninety");
        put(m, 100, "hundred");
        put(m, 1000, "thousand");
        put(m, 100000, "lakh", "lakhs", "lac", "lacs");

        // Gujarati
        put(m, 1, "એક");
        put(m, 2, "બે");
        put(m, 3, "ત્રણ");
        put(m, 4, "ચાર");
        put(m, 5, "પાંચ", "પાચ");
        put(m, 6, "છ");
        put(m, 7, "સાત");
        put(m, 8, "આઠ");
        put(m, 9, "નવ");
        put(m, 10, "દસ");
        put(m, 11, "અગિયાર", "અગ્યાર");
        put(m, 12, "બાર");
        put(m, 13, "તેર");
        put(m, 14, "ચૌદ");
        put(m, 15, "પંદર");
        put(m, 16, "સોળ");
        put(m, 17, "સત્તર");
        put(m, 18, "અઢાર");
        put(m, 19, "ઓગણીસ", "ઓગણિસ");
        put(m, 20, "વીસ");
        put(m, 21, "એકવીસ");
        put(m, 22, "બેવીસ");
        put(m, 23, "તેવીસ");
        put(m, 24, "ચોવીસ");
        put(m, 25, "પચ્ચીસ", "પચીસ");
        put(m, 26, "છવીસ");
        put(m, 27, "સત્તાવીસ");
        put(m, 28, "અઠ્ઠાવીસ");
        put(m, 29, "ઓગણત્રીસ");
        put(m, 30, "ત્રીસ");
        put(m, 31, "એકત્રીસ");
        put(m, 32, "બત્રીસ");
        put(m, 33, "તેત્રીસ");
        put(m, 34, "ચોત્રીસ");
        put(m, 35, "પાંત્રીસ");
        put(m, 36, "છત્રીસ");
        put(m, 37, "સાડત્રીસ");
        put(m, 38, "અડત્રીસ");
        put(m, 39, "ઓગણચાલીસ");
        put(m, 40, "ચાલીસ", "ચાળીસ");
        put(m, 41, "એકતાલીસ");
        put(m, 42, "બેતાલીસ");
        put(m, 43, "ત્રેતાલીસ");
        put(m, 44, "ચુંમાલીસ");
        put(m, 45, "પિસ્તાલીસ");
        put(m, 46, "છેતાલીસ");
        put(m, 47, "સુડતાલીસ");
        put(m, 48, "અડતાલીસ");
        put(m, 50, "પચાસ");
        put(m, 51, "એકાવન");
        put(m, 52, "બાવન");
        put(m, 53, "ત્રેપન");
        put(m, 54, "ચોપન");
        put(m, 55, "પંચાવન");
        put(m, 56, "છપ્પન");
        put(m, 57, "સત્તાવન");
        put(m, 58, "અઠ્ઠાવન");
        put(m, 59, "ઓગણસાઠ");
        put(m, 60, "સાઠ");
        put(m, 61, "એકસઠ");
        put(m, 62, "બાસઠ");
        put(m, 63, "ત્રેસઠ");
        put(m, 64, "ચોસઠ");
        put(m, 65, "પાંસઠ");
        put(m, 66, "છાસઠ");
        put(m, 67, "સડસઠ");
        put(m, 68, "અડસઠ");
        put(m, 69, "અગણસિત્તેર");
        put(m, 70, "સિત્તેર");
        put(m, 71, "એકોતેર");
        put(m, 72, "બોતેર");
        put(m, 73, "ત્રોતેર");
        put(m, 74, "ચુમોતેર");
        put(m, 75, "પંચોતેર");
        put(m, 76, "છોતેર");
        put(m, 77, "સિત્યોતેર");
        put(m, 78, "ઇઠ્યોતેર");
        put(m, 79, "ઓગણાએંસી");
        put(m, 80, "એંસી", "એંસી");
        put(m, 81, "એક્યાસી");
        put(m, 82, "બ્યાસી");
        put(m, 83, "ત્ર્યાસી");
        put(m, 84, "ચોર્યાસી");
        put(m, 85, "પંચાસી");
        put(m, 86, "છ્યાસી");
        put(m, 87, "સિત્યાસી");
        put(m, 88, "ઈઠ્યાસી");
        put(m, 89, "નેવ્યાસી");
        put(m, 90, "નેવું", "નેવુ");
        put(m, 91, "એકાણું");
        put(m, 92, "બાણું");
        put(m, 93, "ત્રાણું");
        put(m, 94, "ચોરાણું");
        put(m, 95, "પંચાણું");
        put(m, 96, "છન્નું");
        put(m, 97, "સત્તાણું");
        put(m, 98, "અઠ્ઠાણું");
        put(m, 99, "નેવ્યાણું");
        put(m, 100, "સો", "શે");
        put(m, 150, "દોઢસો");
        put(m, 250, "અઢીસો");
        put(m, 1000, "હજાર");
        put(m, 100000, "લાખ", "લાખો");

        // Hindi (common spoken amounts)
        put(m, 1, "एक"); put(m, 2, "दो"); put(m, 3, "तीन"); put(m, 4, "चार"); put(m, 5, "पांच", "पाँच");
        put(m, 6, "छह", "छः"); put(m, 7, "सात"); put(m, 8, "आठ"); put(m, 9, "नौ"); put(m, 10, "दस");
        put(m, 20, "बीस"); put(m, 30, "तीस"); put(m, 40, "चालीस"); put(m, 50, "पचास");
        put(m, 60, "साठ"); put(m, 70, "सत्तर"); put(m, 80, "अस्सी"); put(m, 90, "नब्बे");
        put(m, 100, "सौ"); put(m, 1000, "हजार", "हज़ार"); put(m, 100000, "लाख");

        words = m;
        return m;
    }

    public static Result parse(String raw) {
        Result r = new Result();
        if (raw == null) return r;
        String text = raw.toLowerCase();
        for (int i = 0; i < 10; i++) {
            text = text.replace(GU_DIGITS[i], (char) ('0' + i));
            text = text.replace(HI_DIGITS[i], (char) ('0' + i));
        }
        // "1,500" -> "1500"
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == ',' && i > 0 && i + 1 < text.length()
                    && Character.isDigit(text.charAt(i - 1)) && Character.isDigit(text.charAt(i + 1))) {
                continue;
            }
            sb.append(ch);
        }
        String norm = sb.toString();
        r.type = detectType(norm);
        r.amount = extractAmount(norm);
        return r;
    }

    static String detectType(String text) {
        for (String[] group : KEYWORDS) {
            String key = group[0];
            for (int i = 1; i < group.length; i++) {
                if (text.contains(group[i])) return key;
            }
        }
        return null;
    }

    static double extractAmount(String text) {
        // 0) Special Gujarati / Hindi fractions ("અઢી હજાર" = 2500, "દોઢ હજાર" = 1500, "સવા હજાર" = 1250)
        String compact = text.replaceAll("\\s+", " ").trim();
        if (compact.contains("અઢી હજાર") || compact.contains("અઢી હજાર") || compact.contains("ढाई हजार")) return 2500;
        if (compact.contains("દોઢ હજાર") || compact.contains("डेढ़ हजार") || compact.contains("डेढ हजार")) return 1500;
        if (compact.contains("સવા હજાર") || compact.contains("सवा हजार")) return 1250;
        if (compact.contains("પોણા બે હજાર") || compact.contains("पौने दो हजार")) return 1750;
        if (compact.contains("પોણું હજાર") || compact.contains("पौने हजार")) return 750;

        // 1) digits, also handling a unit word right after the digits ("2 હજાર", "1.5 લાખ")
        Matcher m = NUMBER.matcher(text);
        double best = 0;
        while (m.find()) {
            try {
                double v = Double.parseDouble(m.group());
                String rest = text.substring(m.end()).trim();
                if (rest.startsWith("હજાર") || rest.startsWith("thousand") || rest.startsWith("हजार")) v *= 1000;
                else if (rest.startsWith("લાખ") || rest.startsWith("lakh") || rest.startsWith("लाख")) v *= 100000;
                else if (rest.startsWith("સો") || rest.startsWith("hundred") || rest.startsWith("सौ")) v *= 100;
                if (v > best) best = v;
            } catch (NumberFormatException ignored) {
            }
        }
        if (best > 0) return best;

        // 2) number words
        Map<String, Integer> map = words();
        String[] tokens = text.split("[\\s,.;:!?\\-₹()]+");
        double total = 0;
        double current = 0;
        boolean found = false;
        for (String token : tokens) {
            if (token.isEmpty()) continue;
            Integer v = map.get(token);
            if (v == null && token.length() > 2 && token.endsWith("સો")) {
                String prefix = token.substring(0, token.length() - 2);
                Integer p = map.get(prefix);
                if (p != null && p < 100) {
                    v = p * 100;
                }
            }
            if (v == null) continue;
            found = true;
            if (v >= 100) {
                if (current == 0) current = 1;
                if (v >= 1000) {
                    total += current * v;
                    current = 0;
                } else {
                    current *= v;
                }
            } else {
                current += v;
            }
        }
        return found ? total + current : 0;
    }
}
