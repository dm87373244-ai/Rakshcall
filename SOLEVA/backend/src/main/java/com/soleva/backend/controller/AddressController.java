package com.soleva.backend.controller;

import com.soleva.backend.dto.AddressDTO;
import com.soleva.backend.entity.Address;
import com.soleva.backend.entity.User;
import com.soleva.backend.exception.BadRequestException;
import com.soleva.backend.exception.ResourceNotFoundException;
import com.soleva.backend.repository.AddressRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/addresses")
@RequiredArgsConstructor
public class AddressController {

    private final AddressRepository addressRepository;

    @GetMapping
    public ResponseEntity<List<AddressDTO.Response>> getAddresses(@AuthenticationPrincipal User user) {
        return ResponseEntity.ok(
            addressRepository.findByUserId(user.getId()).stream()
                .map(this::toResponse).collect(Collectors.toList()));
    }

    @PostMapping
    public ResponseEntity<AddressDTO.Response> addAddress(
            @AuthenticationPrincipal User user,
            @Valid @RequestBody AddressDTO.Request request) {

        if (Boolean.TRUE.equals(request.getIsDefault())) {
            addressRepository.findByUserIdAndIsDefaultTrue(user.getId())
                .ifPresent(a -> { a.setIsDefault(false); addressRepository.save(a); });
        }

        Address address = Address.builder()
            .user(user).fullName(request.getFullName()).phone(request.getPhone())
            .addressLine1(request.getAddressLine1()).addressLine2(request.getAddressLine2())
            .city(request.getCity()).state(request.getState()).pinCode(request.getPinCode())
            .country(request.getCountry() != null ? request.getCountry() : "India")
            .addressType(request.getAddressType())
            .isDefault(Boolean.TRUE.equals(request.getIsDefault()))
            .build();

        return ResponseEntity.ok(toResponse(addressRepository.save(address)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AddressDTO.Response> updateAddress(
            @AuthenticationPrincipal User user,
            @PathVariable Long id,
            @Valid @RequestBody AddressDTO.Request request) {

        Address address = addressRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Address", id));
        if (!address.getUser().getId().equals(user.getId())) throw new BadRequestException("Not authorized");

        if (Boolean.TRUE.equals(request.getIsDefault())) {
            addressRepository.findByUserIdAndIsDefaultTrue(user.getId())
                .ifPresent(a -> { if (!a.getId().equals(id)) { a.setIsDefault(false); addressRepository.save(a); } });
        }

        address.setFullName(request.getFullName()); address.setPhone(request.getPhone());
        address.setAddressLine1(request.getAddressLine1()); address.setAddressLine2(request.getAddressLine2());
        address.setCity(request.getCity()); address.setState(request.getState());
        address.setPinCode(request.getPinCode()); address.setAddressType(request.getAddressType());
        address.setIsDefault(Boolean.TRUE.equals(request.getIsDefault()));

        return ResponseEntity.ok(toResponse(addressRepository.save(address)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteAddress(@AuthenticationPrincipal User user, @PathVariable Long id) {
        Address address = addressRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Address", id));
        if (!address.getUser().getId().equals(user.getId())) throw new BadRequestException("Not authorized");
        addressRepository.delete(address);
        return ResponseEntity.ok().build();
    }

    private AddressDTO.Response toResponse(Address a) {
        return AddressDTO.Response.builder()
            .id(a.getId()).fullName(a.getFullName()).phone(a.getPhone())
            .addressLine1(a.getAddressLine1()).addressLine2(a.getAddressLine2())
            .city(a.getCity()).state(a.getState()).pinCode(a.getPinCode())
            .country(a.getCountry()).addressType(a.getAddressType())
            .isDefault(a.getIsDefault()).createdAt(a.getCreatedAt())
            .build();
    }
}
