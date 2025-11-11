/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Main.java to edit this template
 */
package App;

/**
 *
 * @author user
 */
public class PAge {
      int petAge;
    public PAge(String name)
    {
        System.out.println("Passed name is" + name);
    }
    public void setAge (int age)
    {
        petAge=age;
    }
    
    public int getAge()
    {
        System.out.println("Puppy's age is" +petAge);
        return petAge;
    }
    public static void main(String[] args) {
        PAge myPet = new PAge("Tommy");
        myPet.setAge(2);
        myPet.getAge();
        System.out.println("Variable value"+myPet.petAge);
    }
    
}
