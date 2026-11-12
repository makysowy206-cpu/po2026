package agh.po.zadania;

import agh.po.animals.Animal;
import agh.po.animals.Dog;
import agh.po.animals.Parrot;
import agh.po.animals.Snake;
import agh.po.animals.Lion;

import java.util.Random;

public class Zoo {
    public static void main(String[] args) {
        Animal[] animals = new Animal[100];
        Random random = new Random();

        for (int i=0; i< 100; i++){
            int r =random.nextInt(4);
            if(r == 0) animals[i] = new Parrot();
            if(r == 1) animals[i] = new Dog();
            if(r == 2) animals[i] = new Snake();
            if(r == 3) animals[i] = new Lion();
        }
        int suma = 0;
        for (int i=0;i< 100 ; i++){
            System.out.print(animals[i].getDescription());
            System.out.print(" ");
            System.out.println(animals[i].getLegs());


            suma += animals[i].getLegs();
        }
        System.out.println("suma nóg " + suma);

    }
}
