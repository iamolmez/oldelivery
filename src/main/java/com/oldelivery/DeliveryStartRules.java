package com.oldelivery;

final class DeliveryStartRules {
    enum Problem { NONE, NO_REQUIREMENTS, TOWNY_UNAVAILABLE }

    private DeliveryStartRules() { }

    static Problem validate(int requirementCount, boolean townDelivery, boolean townyAvailable) {
        if (requirementCount <= 0) return Problem.NO_REQUIREMENTS;
        if (townDelivery && !townyAvailable) return Problem.TOWNY_UNAVAILABLE;
        return Problem.NONE;
    }

    static String messageKey(boolean active,boolean enabled,Problem validation){
        if(active)return "command-delivery-already-active";
        if(!enabled)return "command-delivery-disabled";
        return switch(validation){
            case NO_REQUIREMENTS->"delivery-start-no-requirements";
            case TOWNY_UNAVAILABLE->"delivery-start-towny-required";
            case NONE->"delivery-start-failed";
        };
    }
}
