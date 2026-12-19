package ru.qa.qa_tools.model;

public record DiffItem(String testCaseId, TestResultStatus prevResult, TestResultStatus currResult) { }
