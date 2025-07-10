package smalldemos.ifx;

public class DemoImplicitReturnThis {
    private int x;

    public void setX(int x) {
        this.x = x;
    }

    public void entryPoint(int input) {
        setX(input);
    }
}
