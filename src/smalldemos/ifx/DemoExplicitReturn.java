package smalldemos.ifx;

public class DemoExplicitReturn {
    public static int addTen(int x) {
        return x + 10;
    }

    public void entryPoint(int input) {
        int result = addTen(input);
    }
}



