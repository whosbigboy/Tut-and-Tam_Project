package com.whosbigboy.tutandtam.service;

import com.whosbigboy.tutandtam.entity.Contract;

/** Абстракция платёжного шлюза: заглушку можно заменить, не меняя бизнес-логику. */
public interface PaymentService {

    PaymentResult pay(Contract contract);
}
