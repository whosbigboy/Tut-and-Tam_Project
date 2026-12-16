package com.whosbigboy.tutandtam.service;

import com.whosbigboy.tutandtam.dto.AuthDtos;
import com.whosbigboy.tutandtam.entity.Contract;
import com.whosbigboy.tutandtam.entity.MemberList;
import com.whosbigboy.tutandtam.entity.Tourist;
import com.whosbigboy.tutandtam.repository.ContractRepository;
import com.whosbigboy.tutandtam.repository.GuideRepository;
import com.whosbigboy.tutandtam.repository.ManagerRepository;
import com.whosbigboy.tutandtam.repository.MemberListRepository;
import com.whosbigboy.tutandtam.repository.TourRepository;
import com.whosbigboy.tutandtam.repository.TouristRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private ContractRepository contractRepository;
    @Mock
    private MemberListRepository memberListRepository;
    @Mock
    private TouristRepository touristRepository;
    @Mock
    private GuideRepository guideRepository;
    @Mock
    private ManagerRepository managerRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private TourRepository tourRepository;
    @Mock
    private ContractAttemptLimiter attemptLimiter;

    @InjectMocks
    private AuthService authService;

    @Test
    void checkContract_returnsAtMostEightMembers() {
        Contract contract = new Contract();
        contract.setId("c-1");
        contract.setNumber("CN-100");

        List<MemberList> members = IntStream.rangeClosed(1, 10)
                .mapToObj(i -> {
                    MemberList member = new MemberList();
                    member.setId("m-" + i);
                    member.setContractId("c-1");
                    member.setTouristId("t-" + i);
                    return member;
                }).toList();

        List<Tourist> tourists = IntStream.rangeClosed(1, 8)
                .mapToObj(i -> {
                    Tourist tourist = new Tourist();
                    tourist.setId("t-" + i);
                    tourist.setFio("Tourist " + i);
                    return tourist;
                }).toList();

        when(contractRepository.findByNumber("CN-100")).thenReturn(Optional.of(contract));
        when(memberListRepository.findByContractId("c-1")).thenReturn(members);
        when(touristRepository.findByIdIn(anyCollection())).thenReturn(tourists);

        AuthDtos.ContractAuthResponse response = authService.checkContract("CN-100");

        assertThat(response.found()).isTrue();
        assertThat(response.members()).hasSize(8);
    }

    @Test
    void checkContract_matchesTouristByTelegramUsername() {
        Contract contract = new Contract();
        contract.setId("c-1");
        contract.setNumber("CN-100");

        MemberList m1 = new MemberList();
        m1.setId("m-1");
        m1.setContractId("c-1");
        m1.setTouristId("t-1");
        MemberList m2 = new MemberList();
        m2.setId("m-2");
        m2.setContractId("c-1");
        m2.setTouristId("t-2");

        Tourist t1 = new Tourist();
        t1.setId("t-1");
        t1.setFio("Первый Турист");
        t1.setTgUsername("first_user");
        Tourist t2 = new Tourist();
        t2.setId("t-2");
        t2.setFio("Второй Турист");
        t2.setTgUsername("second_user");

        when(contractRepository.findByNumber("CN-100")).thenReturn(Optional.of(contract));
        when(memberListRepository.findByContractId("c-1")).thenReturn(List.of(m1, m2));
        when(touristRepository.findByIdIn(anyCollection())).thenReturn(List.of(t1, t2));

        AuthDtos.ContractAuthResponse response = authService.checkContract("CN-100", 42L, "@Second_User");

        assertThat(response.found()).isTrue();
        assertThat(response.members()).hasSize(2);
        assertThat(response.matchedTouristId()).isEqualTo("t-2");
        assertThat(response.matchedFio()).isEqualTo("Второй Турист");
    }

    @Test
    void checkContract_matchesSoleMemberWithoutUsername() {
        Contract contract = new Contract();
        contract.setId("c-1");
        contract.setNumber("CN-100");
        MemberList m1 = new MemberList();
        m1.setId("m-1");
        m1.setContractId("c-1");
        m1.setTouristId("t-1");
        Tourist t1 = new Tourist();
        t1.setId("t-1");
        t1.setFio("Единственный Турист");

        when(contractRepository.findByNumber("CN-100")).thenReturn(Optional.of(contract));
        when(memberListRepository.findByContractId("c-1")).thenReturn(List.of(m1));
        when(touristRepository.findByIdIn(anyCollection())).thenReturn(List.of(t1));

        AuthDtos.ContractAuthResponse response = authService.checkContract("CN-100", 42L, "unmatched_user");

        assertThat(response.matchedTouristId()).isEqualTo("t-1");
        assertThat(response.matchedFio()).isEqualTo("Единственный Турист");
    }
}
