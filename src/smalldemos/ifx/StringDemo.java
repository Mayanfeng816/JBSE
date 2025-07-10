package smalldemos.ifx;

public class StringDemo {

    public boolean a = false;
    public boolean b = false;

    public void StringIf(String input) {
        if(input == null || input.isEmpty()){
            a = false;
            b = false;
            return;
        }

        char first = input.charAt(0);
        if(first < 'C'){
            a = true;
            b = false;
        }
        else if(first == 'C'){
            a = true;
            b = false;
        }
        else {
            a = true;
            b = true;
        }
    }
}
