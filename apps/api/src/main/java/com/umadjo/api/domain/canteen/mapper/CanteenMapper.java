package com.umadjo.api.domain.canteen.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import com.umadjo.api.domain.canteen.dto.CanteenDetailResponse;
import com.umadjo.api.domain.canteen.dto.CanteenFiadoResponse;
import com.umadjo.api.domain.canteen.dto.CanteenItemResponse;
import com.umadjo.api.domain.canteen.dto.CanteenSummaryResponse;
import com.umadjo.api.domain.canteen.dto.DebtorItemResponse;
import com.umadjo.api.domain.canteen.dto.DebtorOpenFiadoResponse;
import com.umadjo.api.domain.canteen.dto.DebtorSuggestionResponse;
import com.umadjo.api.domain.canteen.entity.Canteen;
import com.umadjo.api.domain.canteen.entity.Fiado;
import com.umadjo.api.domain.canteen.repository.CanteenTotals;
import com.umadjo.api.domain.canteen.repository.CanteenYearTotals;
import com.umadjo.api.domain.canteen.repository.DebtorOpenTotals;
import com.umadjo.api.domain.canteen.repository.DebtorSuggestion;

@Component
public class CanteenMapper {

    public CanteenSummaryResponse toSummary(CanteenYearTotals totals) {
        return new CanteenSummaryResponse(totals.getReceivedCents(), totals.getOpenFiadosCents(),
                totals.getReceivedCents() + totals.getOpenFiadosCents());
    }

    public CanteenItemResponse toItem(CanteenTotals totals) {
        return new CanteenItemResponse(totals.getId(), totals.getName(), totals.getDate(), totals.getReceivedCents(),
                totals.getOpenFiadosCents(), totals.getReceivedCents() + totals.getOpenFiadosCents(), totals.getOpenCount(),
                totals.getResolvedCount());
    }

    public CanteenDetailResponse toDetail(Canteen canteen, List<Fiado> fiados) {
        long openFiadosCents = 0;
        long openCount = 0;
        for (Fiado fiado : fiados) {
            if (fiado.isOpen()) {
                openFiadosCents += fiado.getAmountCents();
                openCount++;
            }
        }
        return new CanteenDetailResponse(canteen.getId(), canteen.getName(), canteen.getDate(), canteen.getReceivedCents(),
                openFiadosCents, canteen.getReceivedCents() + openFiadosCents, openCount, fiados.size() - openCount,
                fiados.stream().map(this::toCanteenFiado).toList());
    }

    public CanteenFiadoResponse toCanteenFiado(Fiado fiado) {
        return new CanteenFiadoResponse(fiado.getId(), fiado.getDebtor().getId(), fiado.getDebtor().getName(),
                fiado.getDescription(), fiado.getAmountCents(), fiado.getStatus(), fiado.getResolvedAt());
    }

    public DebtorItemResponse toDebtorItem(DebtorOpenTotals totals) {
        return new DebtorItemResponse(totals.getId(), totals.getName(), totals.getOpenCents(), totals.getOpenCount(),
                totals.getCanteenCount());
    }

    public DebtorSuggestionResponse toSuggestion(DebtorSuggestion suggestion) {
        return new DebtorSuggestionResponse(suggestion.getId(), suggestion.getName(), suggestion.getOpenCents());
    }

    public DebtorSuggestionResponse toSuggestion(DebtorOpenTotals totals) {
        return new DebtorSuggestionResponse(totals.getId(), totals.getName(), totals.getOpenCents());
    }

    public DebtorOpenFiadoResponse toDebtorOpenFiado(Fiado fiado) {
        Canteen canteen = fiado.getCanteen();
        return new DebtorOpenFiadoResponse(fiado.getId(), canteen.getId(), canteen.getName(), canteen.getDate(),
                fiado.getDescription(), fiado.getAmountCents());
    }
}
