Feature: Read, update and delete listings

  Background:
    Given an empty listing catalog

  Scenario: A client browses a sorted page of listings
    Given a listing titled "Desk" exists
    And a listing titled "Chair" exists
    When a client lists page 1 with size 1 sorted by title
    Then the page contains only "Desk" out of 2 listings

  Scenario: A client retrieves a listing
    Given a listing titled "Chair" exists
    When a client retrieves that listing
    Then the response status is 200
    And the response listing has title "Chair" and version 0

  Scenario: An update succeeds once for a particular ETag
    Given a listing titled "Chair" exists
    When a client replaces the listing with this data using its original ETag
      """
      {"title":"Desk","description":"A useful item","category":"Furniture",
       "condition":"GOOD","priceCredits":10,"locality":"Bucharest"}
      """
    Then the response status is 200
    And the response listing has title "Desk" and version 1
    When a client replaces the listing with this data using its original ETag
      """
      {"title":"Stale title","description":"A useful item","category":"Furniture",
       "condition":"GOOD","priceCredits":10,"locality":"Bucharest"}
      """
    Then the response status is 412
    When a client retrieves that listing
    Then the response status is 200
    And the response listing has title "Desk" and version 1

  Scenario: A deleted listing is no longer available
    Given a listing titled "Chair" exists
    When a client deletes the listing using its original ETag
    Then the response status is 204
    When a client retrieves that listing
    Then the response status is 404
    And the catalog remains empty
