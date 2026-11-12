package agh.po.animals;

public abstract class Animal {
    String name;
    int legs;

    public int getLegs() {
        return legs;
    }


    public abstract String getDescription();


}
