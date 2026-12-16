package com.whosbigboy.tutandtam.service;

import com.whosbigboy.tutandtam.entity.Contract;
import com.whosbigboy.tutandtam.entity.PendingContractNotification;
import com.whosbigboy.tutandtam.entity.Tour;
import com.whosbigboy.tutandtam.entity.Tourist;
import com.whosbigboy.tutandtam.repository.ContractRepository;
import com.whosbigboy.tutandtam.repository.MemberListRepository;
import com.whosbigboy.tutandtam.repository.PendingContractNotificationRepository;
import com.whosbigboy.tutandtam.repository.TourRepository;
import com.whosbigboy.tutandtam.repository.TouristRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContractNotifierTest {

    @Mock
    private ContractRepository contractRepository;
    @Mock
    private TourRepository tourRepository;
    @Mock
    private TouristRepository touristRepository;
    @Mock
    private MemberListRepository memberListRepository;
    @Mock
    private PendingContractNotificationRepository pendingRepository;
    @Mock
    private NotificationGateway gateway;

    @InjectMocks
    private ContractNotifier notifier;

    @Test
    void notificationContainsContractTourCountAndAmount() {
        Contract contract = new Contract();
        contract.setId("c-1");
        contract.setNumber("TT-2026-ABC234");
        contract.setTourId("t-1");
        contract.setBuyerTouristId("tourist-1");
        contract.setCustomerEmail("buyer@example.com");
        contract.setTouristsCount(2);
        contract.setTotalPrice(new BigDecimal("124000.00"));
        Tourist buyer = new Tourist();
        buyer.setId("tourist-1");
        buyer.setTgId(123456789L);
        Tour tour = new Tour();
        tour.setId("t-1");
        tour.setName("Дагестан: дорога орлов");

        when(contractRepository.findById("c-1")).thenReturn(Optional.of(contract));
        when(tourRepository.findById("t-1")).thenReturn(Optional.of(tour));
        when(memberListRepository.findByContractId("c-1")).thenReturn(java.util.List.of());
        when(touristRepository.findByIdIn(java.util.List.of("tourist-1"))).thenReturn(java.util.List.of(buyer));
        when(gateway.sendAndReport(any())).thenReturn(new NotificationGateway.Delivery(true, 1, 1));

        notifier.notifyPaid("c-1");

        ArgumentCaptor<NotificationGateway.Notification> captor =
                ArgumentCaptor.forClass(NotificationGateway.Notification.class);
        verify(gateway).sendAndReport(captor.capture());
        NotificationGateway.Notification sent = captor.getValue();
        assertThat(sent.kind()).isEqualTo("CONTRACT_PAID");
        assertThat(sent.chatIds()).containsExactly("123456789");
        assertThat(sent.emails()).containsExactly("buyer@example.com");
        assertThat(sent.text())
                .contains("TT-2026-ABC234")
                .contains("Дагестан: дорога орлов")
                .contains("Туристов: 2")
                .contains("124000.00");
        assertThat(contract.getNotificationSentAt()).isNotNull();
        verify(contractRepository).save(contract);
    }

    @Test
    void createdNotificationStaysPendingWhenTelegramIsNotLinked() {
        Contract contract = new Contract();
        contract.setId("c-2");
        contract.setNumber("TT-2026-DEF567");
        contract.setTourId("t-1");
        contract.setBuyerTouristId("tourist-2");
        contract.setCustomerEmail("buyer@example.com");
        contract.setTouristsCount(1);
        contract.setTotalPrice(new BigDecimal("62000.00"));
        Tourist buyer = new Tourist();
        buyer.setId("tourist-2");
        buyer.setTgUsername("buyer");
        Tour tour = new Tour();
        tour.setId("t-1");
        tour.setName("Дагестан: дорога орлов");

        when(contractRepository.findById("c-2")).thenReturn(Optional.of(contract));
        when(tourRepository.findById("t-1")).thenReturn(Optional.of(tour));
        when(memberListRepository.findByContractId("c-2")).thenReturn(java.util.List.of());
        when(touristRepository.findByIdIn(java.util.List.of("tourist-2"))).thenReturn(java.util.List.of(buyer));
        when(pendingRepository.findByContractIdAndTouristIdAndKind("c-2", "tourist-2", "CONTRACT_CREATED"))
                .thenReturn(Optional.empty());
        when(pendingRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(gateway.sendAndReport(any())).thenReturn(new NotificationGateway.Delivery(true, 0, 1));

        notifier.notifyCreated("c-2");

        assertThat(contract.getNotificationSentAt()).isNull();
        verify(pendingRepository).save(any(PendingContractNotification.class));
    }
}
