package com.whosbigboy.tutandtam.service;

/** Событие после коммита заявки: номер договора нужно отправить покупателю. */
public record ContractCreatedEvent(String contractId) {
}
