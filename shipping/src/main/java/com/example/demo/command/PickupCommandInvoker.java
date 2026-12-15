package com.example.demo.command;

public class PickupCommandInvoker {

    public void executeCommand(PickupCommand command) {
        command.execute();
    }
}