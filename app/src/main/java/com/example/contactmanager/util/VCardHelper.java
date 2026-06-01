package com.example.contactmanager.util;

import com.example.contactmanager.model.Contact;

import java.util.ArrayList;
import java.util.List;

public class VCardHelper {

    public static String exportToVCard(Contact c) {
        StringBuilder sb = new StringBuilder();
        sb.append("BEGIN:VCARD\n");
        sb.append("VERSION:3.0\n");

        String fn = c.getFullName();
        if (!fn.isEmpty()) sb.append("FN:").append(fn).append("\n");

        String last = c.getLastName() != null ? c.getLastName() : "";
        String first = c.getFirstName() != null ? c.getFirstName() : "";
        sb.append("N:").append(last).append(";").append(first).append(";;;\n");

        if (notEmpty(c.getPhonePrimary())) {
            sb.append("TEL;TYPE=CELL:").append(c.getPhonePrimary()).append("\n");
        }
        if (notEmpty(c.getPhoneSecondary())) {
            sb.append("TEL;TYPE=HOME:").append(c.getPhoneSecondary()).append("\n");
        }
        if (notEmpty(c.getPhoneWork())) {
            sb.append("TEL;TYPE=WORK:").append(c.getPhoneWork()).append("\n");
        }
        if (notEmpty(c.getEmailPersonal())) {
            sb.append("EMAIL;TYPE=HOME:").append(c.getEmailPersonal()).append("\n");
        }
        if (notEmpty(c.getEmailWork())) {
            sb.append("EMAIL;TYPE=WORK:").append(c.getEmailWork()).append("\n");
        }
        if (notEmpty(c.getCompany())) {
            sb.append("ORG:").append(c.getCompany()).append("\n");
        }
        if (notEmpty(c.getJobTitle())) {
            sb.append("TITLE:").append(c.getJobTitle()).append("\n");
        }
        if (notEmpty(c.getWebsite())) {
            sb.append("URL:").append(c.getWebsite()).append("\n");
        }
        if (notEmpty(c.getBirthday())) {
            sb.append("BDAY:").append(c.getBirthday()).append("\n");
        }
        if (notEmpty(c.getNotes())) {
            sb.append("NOTE:").append(c.getNotes()).append("\n");
        }

        // Address
        String addr = buildAddress(c);
        if (!addr.isEmpty()) {
            sb.append("ADR;TYPE=HOME:;;").append(c.getAddress() != null ? c.getAddress() : "")
                    .append(";").append(c.getCity() != null ? c.getCity() : "")
                    .append(";").append(c.getState() != null ? c.getState() : "")
                    .append(";").append(c.getPostalCode() != null ? c.getPostalCode() : "")
                    .append(";").append(c.getCountry() != null ? c.getCountry() : "")
                    .append("\n");
        }

        sb.append("END:VCARD\n");
        return sb.toString();
    }

    public static String exportAll(List<Contact> contacts) {
        StringBuilder sb = new StringBuilder();
        for (Contact c : contacts) {
            sb.append(exportToVCard(c));
            sb.append("\n");
        }
        return sb.toString();
    }

    public static List<Contact> parseVCards(String vcardContent) {
        List<Contact> contacts = new ArrayList<>();
        String[] cards = vcardContent.split("END:VCARD");
        for (String card : cards) {
            String trimmed = card.trim();
            if (trimmed.isEmpty()) continue;
            Contact contact = parseVCard(trimmed);
            if (contact != null) {
                contacts.add(contact);
            }
        }
        return contacts;
    }

    private static Contact parseVCard(String card) {
        Contact contact = new Contact();
        boolean hasData = false;
        String[] lines = card.split("\n");

        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("BEGIN:") || line.startsWith("VERSION:")) {
                continue;
            }

            String upper = line.toUpperCase();
            String value = line.contains(":") ? line.substring(line.indexOf(':') + 1).trim() : "";

            if (upper.startsWith("FN:")) {
                // Full name handled via N: field
            } else if (upper.startsWith("N:")) {
                String[] nameParts = value.split(";");
                if (nameParts.length >= 1) contact.setLastName(nameParts[0].trim());
                if (nameParts.length >= 2) contact.setFirstName(nameParts[1].trim());
                hasData = true;
            } else if (upper.contains("TEL")) {
                if (upper.contains("WORK")) {
                    contact.setPhoneWork(value);
                } else if (upper.contains("HOME")) {
                    contact.setPhoneSecondary(value);
                } else {
                    if (contact.getPhonePrimary() == null || contact.getPhonePrimary().isEmpty()) {
                        contact.setPhonePrimary(value);
                    }
                }
                hasData = true;
            } else if (upper.contains("EMAIL")) {
                if (upper.contains("WORK")) {
                    contact.setEmailWork(value);
                } else {
                    contact.setEmailPersonal(value);
                }
                hasData = true;
            } else if (upper.startsWith("ORG:")) {
                contact.setCompany(value);
            } else if (upper.startsWith("TITLE:")) {
                contact.setJobTitle(value);
            } else if (upper.startsWith("URL:")) {
                contact.setWebsite(value);
            } else if (upper.startsWith("BDAY:")) {
                contact.setBirthday(value);
            } else if (upper.startsWith("NOTE:")) {
                contact.setNotes(value);
            } else if (upper.contains("ADR")) {
                String[] adrParts = value.split(";");
                if (adrParts.length >= 3) contact.setAddress(adrParts[2].trim());
                if (adrParts.length >= 4) contact.setCity(adrParts[3].trim());
                if (adrParts.length >= 5) contact.setState(adrParts[4].trim());
                if (adrParts.length >= 6) contact.setPostalCode(adrParts[5].trim());
                if (adrParts.length >= 7) contact.setCountry(adrParts[6].trim());
            }
        }

        return hasData ? contact : null;
    }

    private static boolean notEmpty(String s) {
        return s != null && !s.trim().isEmpty();
    }

    private static String buildAddress(Contact c) {
        StringBuilder sb = new StringBuilder();
        if (notEmpty(c.getAddress())) sb.append(c.getAddress());
        if (notEmpty(c.getCity())) sb.append(c.getCity());
        if (notEmpty(c.getState())) sb.append(c.getState());
        if (notEmpty(c.getCountry())) sb.append(c.getCountry());
        return sb.toString();
    }
}
