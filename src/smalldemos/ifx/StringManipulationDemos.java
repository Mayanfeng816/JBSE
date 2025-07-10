package smalldemos.ifx;



public class StringManipulationDemos {

    //1. More data generated from it (appending)
    public static void demoGenerated(String input) {

        String appended = input + "_suffix";

    }

    //2. Data derived (substring)
    public static void demoDerived(String input) {

        String derived = input.length() >= 4 ? input.substring(0, 4) : input;

    }

    //3. Data inferred (e.g., age from DOB)
    public static void demoInferred(String dob) {

        // dob format: YYYY-MM-DD
        String[] parts = dob.split("-");
        int year = Integer.parseInt(parts[0]);
        int currentYear = java.time.LocalDate.now().getYear();
        int age = currentYear - year;
    }

    //4. Value used in conditional check
    public static void demoChecked(String input) {

        if ("admin".equals(input)) {
            System.out.println("Access granted for: " + input);
        } else {
            System.out.println("Access denied for: " + input);
        }
    }

    //5. Value unchanged
    public static void demoUnchanged(String input) {


    }

    //6. String deleted from memory (simulated by nulling)
    public static void demoDeleted(String input) {

        input = null;

    }

    //7. String stored in memory (e.g., in a list)
    public static void demoStored(String input) {

        java.util.List<String> store = new java.util.ArrayList<>();
        store.add(input);

    }

    public static void main(String[] args) {
        String s = "abcd";
        demoGenerated(s);
    }
}

