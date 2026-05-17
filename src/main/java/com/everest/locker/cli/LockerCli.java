package com.everest.locker.cli;

import com.everest.locker.domain.Locker;
import com.everest.locker.domain.Package;
import com.everest.locker.domain.PickupCode;
import com.everest.locker.domain.RetrievalReceipt;
import com.everest.locker.domain.Size;
import com.everest.locker.domain.StorageReceipt;
import com.everest.locker.exception.LockerException;
import com.everest.locker.repository.InMemoryLockerRepository;
import com.everest.locker.service.LockerService;
import com.everest.locker.service.RandomPickupCodeGenerator;
import com.everest.locker.service.SmallestFitLockerAllocationStrategy;
import com.everest.locker.service.TieredStorageChargeCalculator;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Locale;

/**
 * Minimal interactive command-line front-end for the locker system.
 *
 * <p>It is intentionally thin: the real testable code lives in the service
 * and domain layers. The CLI exists so a reviewer can play with the system
 * without writing Java, and to act as living documentation of the public
 * API.
 */
public final class LockerCli {

    private final BufferedReader in;
    private final PrintStream out;
    private final LockerService service;

    public LockerCli(InputStream in, PrintStream out, LockerService service) {
        this.in = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        this.out = out;
        this.service = service;
    }

    public static void main(String[] args) {
        LockerService service = new LockerService(
                new InMemoryLockerRepository(),
                new SmallestFitLockerAllocationStrategy(),
                new RandomPickupCodeGenerator(),
                new TieredStorageChargeCalculator(new BigDecimal("1.00")),
                Clock.systemUTC());
        new LockerCli(System.in, System.out, service).run();
    }

    public void run() {
        printBanner();
        while (true) {
            out.print("locker> ");
            out.flush();
            String line;
            try {
                line = in.readLine();
            } catch (IOException e) {
                out.println("Input error: " + e.getMessage());
                return;
            }
            if (line == null) {
                return;
            }
            line = line.trim();
            if (line.isEmpty()) {
                continue;
            }
            String[] parts = line.split("\\s+");
            String command = parts[0].toLowerCase(Locale.ROOT);
            try {
                switch (command) {
                    case "help":
                        printHelp();
                        break;
                    case "add-locker":
                        handleAddLocker(parts);
                        break;
                    case "list":
                        handleList();
                        break;
                    case "store":
                        handleStore(parts);
                        break;
                    case "pickup":
                        handlePickup(parts);
                        break;
                    case "quit":
                    case "exit":
                        return;
                    default:
                        out.println("Unknown command. Type 'help' for usage.");
                }
            } catch (LockerException ex) {
                out.println("Error: " + ex.getMessage());
            } catch (IllegalArgumentException ex) {
                out.println("Invalid input: " + ex.getMessage());
            }
        }
    }

    private void printBanner() {
        out.println("Smart Package Locker - interactive shell");
        out.println("Type 'help' for the list of commands. 'quit' to exit.");
    }

    private void printHelp() {
        out.println("Commands:");
        out.println("  add-locker <SMALL|MEDIUM|LARGE>          add a new locker");
        out.println("  list                                     list lockers and their state");
        out.println("  store <SMALL|MEDIUM|LARGE> [recipient]   store a package, returns locker id + pickup code");
        out.println("  pickup <lockerId> <pickupCode>           retrieve a package, prints storage charge");
        out.println("  help                                     show this help");
        out.println("  quit                                     exit");
    }

    private void handleAddLocker(String[] parts) {
        if (parts.length < 2) {
            out.println("Usage: add-locker <SMALL|MEDIUM|LARGE>");
            return;
        }
        Size size = parseSize(parts[1]);
        Locker locker = service.createLocker(size);
        out.println("Added " + locker.id());
    }

    private void handleList() {
        var lockers = service.listLockers();
        if (lockers.isEmpty()) {
            out.println("(no lockers configured)");
            return;
        }
        for (Locker l : lockers) {
            out.printf("  %-12s size=%-6s %s%n",
                    l.id(),
                    l.size(),
                    l.isAvailable() ? "AVAILABLE" : "OCCUPIED");
        }
    }

    private void handleStore(String[] parts) {
        if (parts.length < 2) {
            out.println("Usage: store <SMALL|MEDIUM|LARGE> [recipient]");
            return;
        }
        Size size = parseSize(parts[1]);
        String recipient = parts.length >= 3 ? parts[2] : null;
        StorageReceipt receipt = service.store(new Package(size, recipient));
        out.println("Stored. Locker=" + receipt.lockerId()
                + " pickupCode=" + receipt.pickupCode().value());
    }

    private void handlePickup(String[] parts) {
        if (parts.length < 3) {
            out.println("Usage: pickup <lockerId> <pickupCode>");
            return;
        }
        RetrievalReceipt receipt = service.retrieve(parts[1], new PickupCode(parts[2]));
        out.println("Retrieved package " + receipt.retrievedPackage().id()
                + " from locker " + receipt.lockerId());
        out.println("Stored for " + receipt.storedFor()
                + " - storage charge: " + receipt.storageCharge().toPlainString());
    }

    private static Size parseSize(String raw) {
        try {
            return Size.valueOf(raw.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Unknown size '" + raw + "'. Expected SMALL, MEDIUM or LARGE.");
        }
    }
}
