// Auto-detect context path so servlet URLs always work
const contextPath = window.location.pathname.split("/")[1];

document.getElementById("deliveriesFrame").src =
    "/" + contextPath + "/deliveries";
