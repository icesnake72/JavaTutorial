import java.util.Arrays;
import java.util.Collections;
import java.util.Random;

public class Project01 {
  private static final int COUNT = 6;
  private static final int MAX_NUM = 45;

  public static int sequenceFind(int[] arr, int value) {
    for(int i=0; i<arr.length; i++) {
      if (arr[i] == value)
        return i;
    }

    return -1;
  }

  public static void makeRandomNumbers(int[] numbers) {
    Random rand = new Random();
    int i = 0;
    while(i<numbers.length) {
      int tmp = rand.nextInt(1, MAX_NUM+1);
      if (sequenceFind(numbers, tmp) < 0)
        numbers[i++] = tmp;
    }
  }

  public static void printArrary(int[] arr) {
    System.out.println(Arrays.toString(arr));
  }

  public static void main(String[] args) {
    int[] lotto = new int[COUNT];
    makeRandomNumbers(lotto);
    Arrays.sort(lotto);
    printArrary(lotto);

  }
}
//