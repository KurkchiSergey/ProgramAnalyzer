package ru.ben;

import java.util.Random;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

public class TextAnalyzer {

    // Три блокирующие очереди, максимум по 100 строк в каждой
    private static final BlockingQueue<String> queueA = new ArrayBlockingQueue<>(100);
    private static final BlockingQueue<String> queueB = new ArrayBlockingQueue<>(100);
    private static final BlockingQueue<String> queueC = new ArrayBlockingQueue<>(100);

    // Специальный маркер окончания потока
    private static final String END_MARKER = "__END__";

    // Результаты: строка с макс. количеством символа и само количество
    private static volatile String bestStringA = null;
    private static volatile int maxCountA = -1;
    private static volatile String bestStringB = null;
    private static volatile int maxCountB = -1;
    private static volatile String bestStringC = null;
    private static volatile int maxCountC = -1;

    public static void main(String[] args) throws InterruptedException {
        final int totalTexts = 10_000;
        final int length = 100_000;

        // Поток-генератор строк
        Thread generator = new Thread(() -> {
            Random random = new Random();
            String letters = "abc";
            int n = letters.length();

            for (int i = 0; i < totalTexts; i++) {
                StringBuilder sb = new StringBuilder(length);
                for (int j = 0; j < length; j++) {
                    sb.append(letters.charAt(random.nextInt(n)));
                }
                String text = sb.toString();

                // Кладем строку во все три очереди
                try {
                    queueA.put(text);
                    queueB.put(text);
                    queueC.put(text);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }

            // Сигнализируем анализаторам, что генерация завершена:
            // кладем специальный маркер (НЕ null!) в каждую очередь
            try {
                queueA.put(END_MARKER);
                queueB.put(END_MARKER);
                queueC.put(END_MARKER);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        // Анализатор для символа 'a'
        Thread analyzerA = new Thread(() -> {
            while (true) {
                String text;
                try {
                    text = queueA.take();
                } catch (InterruptedException e) {
                    break;
                }

                if (END_MARKER.equals(text)) {
                    break; // маркер конца — выходим
                }

                int count = countChar(text, 'a');
                synchronized (TextAnalyzer.class) {
                    if (count > maxCountA) {
                        maxCountA = count;
                        bestStringA = text;
                    }
                }
            }
        });

        // Анализатор для символа 'b'
        Thread analyzerB = new Thread(() -> {
            while (true) {
                String text;
                try {
                    text = queueB.take();
                } catch (InterruptedException e) {
                    break;
                }

                if (END_MARKER.equals(text)) {
                    break;
                }

                int count = countChar(text, 'b');
                synchronized (TextAnalyzer.class) {
                    if (count > maxCountB) {
                        maxCountB = count;
                        bestStringB = text;
                    }
                }
            }
        });

        // Анализатор для символа 'c'
        Thread analyzerC = new Thread(() -> {
            while (true) {
                String text;
                try {
                    text = queueC.take();
                } catch (InterruptedException e) {
                    break;
                }

                if (END_MARKER.equals(text)) {
                    break;
                }

                int count = countChar(text, 'c');
                synchronized (TextAnalyzer.class) {
                    if (count > maxCountC) {
                        maxCountC = count;
                        bestStringC = text;
                    }
                }
            }
        });

        generator.start();
        analyzerA.start();
        analyzerB.start();
        analyzerC.start();

        generator.join();
        analyzerA.join();
        analyzerB.join();
        analyzerC.join();

        System.out.println("Строка с макс. числом 'a': длина=" + (bestStringA != null ? bestStringA.length() : 0)
                + ", кол-во='a'=" + maxCountA);
        System.out.println("Строка с макс. числом 'b': длина=" + (bestStringB != null ? bestStringB.length() : 0)
                + ", кол-во='b'=" + maxCountB);
        System.out.println("Строка с макс. числом 'c': длина=" + (bestStringC != null ? bestStringC.length() : 0)
                + ", кол-во='c'=" + maxCountC);
    }

    private static int countChar(String s, char ch) {
        int count = 0;
        for (int i = 0; i < s.length(); i++) {
            if (s.charAt(i) == ch) {
                count++;
            }
        }
        return count;
    }
}
