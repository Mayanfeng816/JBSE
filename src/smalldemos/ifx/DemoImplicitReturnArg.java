package smalldemos.ifx;

public class DemoImplicitReturnArg {
    public int x;

    public static void assign(DemoImplicitReturnArg obj, int k) {
        obj.x = k + 10;
    }

    public void entryPoint(int input) {
        assign(this, input);
    }
}
