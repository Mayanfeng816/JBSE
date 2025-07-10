package smalldemos.ifx;


import static jbse.meta.Analysis.ass3rt;

public class IfExample {
    boolean a= false, b;
    public void m(int x,int y ) {

        if (x > 0) {
            y = x;
            a = true;
        } else {
            y = x+10;
            a = false;
        }

        //ass3rt (a == b);
    }
}
