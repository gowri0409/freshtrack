package com.foodexpiry.entity;

/** What happened to a food item. Only ACTIVE items are part of the live inventory. */
public enum Disposition {
    ACTIVE,
    CONSUMED,
    WASTED
}
