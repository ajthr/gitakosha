# Gitakosha support and daily quote

The boards use Gitakosha’s warm palette and reading typography. The support page has desktop and mobile layouts. The quote widget has desktop and mobile layouts in both light and dark, with a passage from Bhagavad Gītā 2.47.

Open `preview.html` to review the boards. The plugin creates individual, editable Penpot elements and wires the prototype interactions for project resources. The GitHub links are live. The reader and verse links use the proposed `gitakosha.org` domain. The three payment buttons await the project’s payment and sponsorship URLs.

## Import into local Penpot

1. Serve this directory on localhost if the preview server has stopped.

   ```sh
   python3 design/penpot-support/serve.py
   ```

2. Open the intended design file in the Gitakosha project at `http://localhost:9001`.
3. In Penpot, open **Plugins → Load from URL** and enter `http://localhost:9403/manifest.json`.
4. Run **Gitakosha Support and Daily Quote**, then select **Add six boards**. The plugin adds one **Support & Daily Quote** page.

The mobile quote shows a short excerpt and opens the full verse. The desktop widget has room for the complete translation. In an implementation, use the same daily verse and deep link across both sizes, and let the desktop card grow for longer translations.
