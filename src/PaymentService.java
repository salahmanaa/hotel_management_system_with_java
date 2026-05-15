import java.util.Random;

public class PaymentService {
     public static boolean pay() {
        try {
            Thread.sleep(1000 + new Random().nextInt(2000)); // simule latence
        } catch (InterruptedException e) {}

        return new Random().nextInt(10) > 2; // 70% succès
    }
}
