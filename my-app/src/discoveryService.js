import apiFetch from "./apiFetch";

export async function fetchGenres() {
    const res = await apiFetch("/genres");
    return res.json();
}

export async function searchArtistsByName(name) {
    const res = await apiFetch(`/discovery/search?name=${encodeURIComponent(name)}`);
    return res.json();
}

export async function fetchFilteredArtists(filterData) {
    const res = await apiFetch("/discovery/filter", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(filterData),
    });
    return res.json();
}
