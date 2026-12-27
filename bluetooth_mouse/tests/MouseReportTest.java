package jp.phonemouse.app;
import java.util.Arrays;
public class MouseReportTest {
  private static void check(boolean condition) { if (!condition) throw new AssertionError(); }
  public static void main(String[] args) {
    check(Arrays.equals(MouseReport.pack(1,5,-7,1),new byte[]{1,5,-7,1}));
    check(Arrays.equals(MouseReport.pack(15,200,-200,0),new byte[]{7,127,-127,0}));
    check(Arrays.equals(MouseReport.pack(0,0,0,0),new byte[]{0,0,0,0}));
    check(MouseReport.ID==1);
    System.out.println("PASS: report encoding");
  }
}
