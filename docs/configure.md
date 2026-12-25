# Configure

Click the **World Clock** widget in the IDE status bar or open **Settings > Appearance > World Clock**. Hover over the widget to see each zone's local date and time and its zone ID.

1. Select **Add zone** to add Toronto (`America/Toronto`), then choose another time zone from the editable list or type an ID, such as `Europe/Paris`.
2. Edit **Label** to name a zone. A blank label uses the default for that zone. Changing the zone updates a blank or default label and leaves a custom label alone.
3. Select a row and use **Move up**, **Move down**, or **Remove**. You must keep at least one zone.
4. Turn on **12-hour clock** for AM/PM or **Show seconds** for second-by-second updates. **Reset defaults** restores Bangalore (`Asia/Kolkata`), Dublin (`Europe/Dublin`), and New York (`America/New_York`) in 24-hour format without seconds.
5. Select **Apply** or **OK**. Any cell edit in progress is committed. If a time zone ID is blank or invalid, the error identifies its row and the changes are not saved.

After a successful apply, open widgets refresh immediately. The clock then updates on minute boundaries, or on second boundaries when **Show seconds** is enabled. Daylight saving time follows the time zone rules supplied by Java. The widget uses the active IDE theme.
