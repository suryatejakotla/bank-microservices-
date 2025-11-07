package com.bankapplicationmicroservices.customer_service.service;

import com.bankapplicationmicroservices.customer_service.dto.CustomerDto;
import com.bankapplicationmicroservices.customer_service.entity.Customer;
import com.bankapplicationmicroservices.customer_service.exception.CustomerNotFoundException;
import com.bankapplicationmicroservices.customer_service.mapper.CustomerMapper;
import com.bankapplicationmicroservices.customer_service.repository.CustomerRepo;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class CustomerServiceTest {

    @InjectMocks
    private CustomerService customerService;

    @Mock
    private CustomerRepo customerRepo;

    @Mock
    private CustomerMapper customerMapper;

    private CustomerDto sampleDto;
    private Customer sampleEntity;

    @BeforeEach
    void setup() {
        sampleDto = new CustomerDto(100L, "Surya","RTQPS7399A", "surya@example.com", "9999999999");
        sampleEntity = new Customer();
        sampleEntity.setCustomerId(100L);
        sampleEntity.setUsername("Surya");
        sampleEntity.setEmail("RTQPS7399A");
        sampleEntity.setEmail("surya@example.com");
        sampleEntity.setPhone("9999999999");
    }

    @Test
    @Order(1)
    void testCreateCustomer() {
        when(customerMapper.toEntity(any(CustomerDto.class))).thenReturn(sampleEntity);
        when(customerRepo.save(any(Customer.class))).thenReturn(sampleEntity);
        when(customerMapper.toDto(any(Customer.class))).thenReturn(sampleDto);

        CustomerDto saved = customerService.createCustomer(sampleDto);

        assertThat(saved.getCustomerId()).isEqualTo(100L);
        verify(customerRepo, times(1)).save(any());
    }

    @Test
    @Order(2)
    void testGetCustomerById() {
        when(customerRepo.findById(100L)).thenReturn(Optional.of(sampleEntity));
        when(customerMapper.toDto(sampleEntity)).thenReturn(sampleDto);

        CustomerDto found = customerService.getCustomerById(100L);

        assertThat(found).isNotNull();
        assertThat(found.getUsername()).isEqualTo("Surya");
    }

    @Test
    @Order(3)
    void testGetAllCustomers() {
        when(customerRepo.findAll()).thenReturn(List.of(sampleEntity));
        when(customerMapper.toDto(sampleEntity)).thenReturn(sampleDto);

        List<CustomerDto> result = customerService.getAllCustomers();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getUsername()).isEqualTo("Surya");
    }

    @Test
    @Order(4)
    void testUpdateCustomer() {
        when(customerRepo.findById(100L)).thenReturn(Optional.of(sampleEntity));
        when(customerRepo.save(any())).thenReturn(sampleEntity);
        when(customerMapper.toDto(any())).thenReturn(sampleDto);

        CustomerDto updateDto = new CustomerDto(100L, "Updated","TYSSU8888A", "updated@example.com", "8888888888");
        CustomerDto updated = customerService.upDateCustomer(100L, updateDto);

        assertThat(updated.getUsername()).isEqualTo("Updated");
    }

    @Test
    @Order(5)
    void testDeleteCustomer() {
        when(customerRepo.existsById(100L)).thenReturn(true);
        doNothing().when(customerRepo).deleteById(100L);

        customerService.delete(100L);

        verify(customerRepo, times(1)).deleteById(100L);
    }

    @Test
    @Order(6)
    void testGetCustomerById_NotFound() {
        when(customerRepo.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.getCustomerById(999L))
                .isInstanceOf(CustomerNotFoundException.class)
                .hasMessageContaining("999");
    }
}
