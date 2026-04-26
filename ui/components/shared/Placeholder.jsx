import React from "react";

const Placeholder = ({ title, description }) => (
    <div>
        <h2>{title}</h2>

        {description && <p>{description}</p>}
    </div>
);

export default Placeholder;
