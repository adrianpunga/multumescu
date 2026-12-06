Feature: Create a listing

  Background:
    Given an empty listing catalog

  Scenario: A client can retrieve the listing they created
    When a client submits this listing
      """
      {"title":"Chair","description":"A sturdy used chair","category":"Furniture",
       "condition":"GOOD","priceCredits":10,"locality":"Bucharest"}
      """
    Then the listing is created and can be retrieved with title "Chair"

  Scenario Outline: Invalid listing fields are rejected before saving
    When a client submits this listing
      """
      {"title":"<title>","description":"A sturdy used chair","category":"Furniture",
       "condition":"GOOD","priceCredits":<price>,"locality":"Bucharest"}
      """
    Then the request is rejected with a validation error for "<field>"
    And the catalog remains empty

    Examples:
      | title | price | field        |
      |       | 10    | title        |
      | Chair | -1    | priceCredits |
      | Chair | 20    | priceCredits |
