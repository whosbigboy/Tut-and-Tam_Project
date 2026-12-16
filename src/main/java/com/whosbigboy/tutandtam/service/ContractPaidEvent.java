package com.whosbigboy.tutandtam.service;

/** Событие «договор оплачен»: уведомление отправляется после коммита транзакции. */
public record ContractPaidEvent(String contractId) {
}
