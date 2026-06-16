package com.stock.runner;

import com.stock.allinone.StockManagementApp;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class AppRunner {
    public static void main(String[] args) throws Exception {
        System.out.println("=== Stock Management System ===");
        
        // Start embedded server
        StockManagementApp.main(new String[0]);
    }
}